package com.Shubham.CampusGuide.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Service;
import redis.clients.jedis.JedisPooled;
import redis.clients.jedis.exceptions.JedisDataException;
import redis.clients.jedis.search.FTCreateParams;
import redis.clients.jedis.search.IndexDataType;
import redis.clients.jedis.search.Query;
import redis.clients.jedis.search.SearchResult;
import redis.clients.jedis.search.schemafields.SchemaField;
import redis.clients.jedis.search.schemafields.TextField;
import redis.clients.jedis.search.schemafields.VectorField;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Semantic query cache backed by Redis Stack (RediSearch HNSW vector index).
 *
 * <p>How it works:
 * <ol>
 *   <li>On first call for a question, embed the question via {@link EmbeddingModel}.</li>
 *   <li>Run a KNN=1 search against the HNSW index stored in Redis.</li>
 *   <li>If the nearest neighbour has cosine similarity ≥ threshold → return cached answer.</li>
 *   <li>Otherwise return empty, and the caller should run the full pipeline then call
 *       {@link #putCache(String, String)} to store the result.</li>
 * </ol>
 *
 * <p>Index name: {@code idx:semantic-cache}
 * <p>Key prefix: {@code semantic-cache:}
 */
@Slf4j
@Service
public class SemanticCacheService {

    private static final String INDEX_NAME    = "idx:semantic-cache";
    private static final String KEY_PREFIX    = "semantic-cache:";
    private static final String FIELD_VEC     = "embedding";
    private static final String FIELD_ANSWER  = "answer";
    private static final String FIELD_QUESTION = "question";

    private final JedisPooled jedis;
    private final EmbeddingModel embeddingModel;

    @Value("${cache.semantic.ttl-seconds:86400}")
    private long ttlSeconds;

    @Value("${cache.semantic.similarity-threshold:0.92}")
    private double similarityThreshold;

    // Resolved lazily on first embed call
    private volatile int embeddingDimension = -1;

    public SemanticCacheService(JedisPooled jedis, EmbeddingModel embeddingModel) {
        this.jedis = jedis;
        this.embeddingModel = embeddingModel;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Index bootstrap
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Creates the HNSW vector index in Redis on application startup.
     * Idempotent — silently skips if the index already exists.
     */
    @Bean
    public ApplicationRunner ensureSemanticCacheIndex() {
        return args -> {
            try {
                // Resolve embedding dimension by embedding a short probe string
                int dim = getEmbeddingDimension();
                log.info("Embedding dimension resolved: {}", dim);

                SchemaField[] schema = {
                        TextField.of(FIELD_QUESTION),
                        TextField.of(FIELD_ANSWER),
                        VectorField.builder()
                                .fieldName(FIELD_VEC)
                                .algorithm(VectorField.VectorAlgorithm.HNSW)
                                .attributes(Map.of(
                                        "TYPE",             "FLOAT32",
                                        "DIM",              dim,
                                        "DISTANCE_METRIC",  "COSINE",
                                        "M",                16,
                                        "EF_CONSTRUCTION",  200
                                ))
                                .build()
                };

                jedis.ftCreate(
                        INDEX_NAME,
                        FTCreateParams.createParams()
                                .on(IndexDataType.HASH)
                                .prefix(KEY_PREFIX),
                        schema
                );

                log.info("RediSearch HNSW index '{}' created successfully (dim={}, metric=COSINE)",
                        INDEX_NAME, dim);

            } catch (JedisDataException e) {
                if (e.getMessage() != null && e.getMessage().contains("Index already exists")) {
                    log.info("RediSearch index '{}' already exists — skipping creation", INDEX_NAME);
                } else {
                    log.error("Failed to create RediSearch index '{}': {}", INDEX_NAME, e.getMessage(), e);
                }
            }
        };
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Public API
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Checks the semantic cache for a cached answer to {@code question}.
     *
     * <p>Embeds the question and runs a KNN=1 search. If the nearest cached
     * embedding has cosine similarity ≥ the configured threshold, returns
     * the cached answer. Otherwise returns empty.
     *
     * @param question the raw user question
     * @return an {@link Optional} containing the cached answer, or empty if no hit
     */
    public Optional<String> checkCache(String question) {
        try {
            float[] queryVec = embed(question);
            byte[] queryVecBytes = floatsToBytes(queryVec);

            // KNN query: find 1 nearest vector and return its COSINE distance + answer
            String queryStr = "*=>[KNN 1 @" + FIELD_VEC + " $vec AS __vec_score]";
            Query q = new Query(queryStr)
                    .addParam("vec", queryVecBytes)
                    .returnFields(FIELD_ANSWER, FIELD_QUESTION, "__vec_score")
                    .setSortBy("__vec_score", true)
                    .dialect(2);

            SearchResult result = jedis.ftSearch(INDEX_NAME, q);

            if (result.getTotalResults() == 0) {
                log.debug("Cache MISS (empty index) for: '{}'", question);
                return Optional.empty();
            }

            redis.clients.jedis.search.Document doc = result.getDocuments().get(0);
            String scoreStr = (String) doc.get("__vec_score");
            // RediSearch COSINE returns distance (0 = identical, 2 = opposite)
            double distance   = (scoreStr != null) ? Double.parseDouble(scoreStr) : 1.0;
            double similarity = 1.0 - distance;   // convert to similarity score [0, 1]

            String cachedQuestion = (String) doc.get(FIELD_QUESTION);
            log.info("Nearest cache entry: '{}' | cosine-similarity={} | threshold={}",
                    cachedQuestion, String.format("%.4f", similarity), similarityThreshold);

            if (similarity >= similarityThreshold) {
                String cachedAnswer = (String) doc.get(FIELD_ANSWER);
                log.info("[SEMANTIC CACHE HIT] similarity={} for question: '{}'",
                        String.format("%.4f", similarity), question);
                return Optional.ofNullable(cachedAnswer);
            }

            log.debug("Cache MISS (similarity={} < threshold={}) for: '{}'",
                    String.format("%.4f", similarity), similarityThreshold, question);
            return Optional.empty();

        } catch (Exception e) {
            log.warn("SemanticCache check failed — bypassing cache: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Stores a question + answer pair in the semantic cache with TTL.
     *
     * <p>The question is embedded and stored in the HNSW index. The entry
     * expires after {@code cache.semantic.ttl-seconds} seconds.
     *
     * @param question the question that was answered
     * @param answer   the LLM-generated answer
     */
    public void putCache(String question, String answer) {
        try {
            float[] vec = embed(question);
            byte[] vecBytes = floatsToBytes(vec);

            String key = KEY_PREFIX + UUID.randomUUID();

            Map<byte[], byte[]> fields = new HashMap<>();
            fields.put(FIELD_VEC.getBytes(),      vecBytes);
            fields.put(FIELD_QUESTION.getBytes(),  question.getBytes());
            fields.put(FIELD_ANSWER.getBytes(),    answer.getBytes());

            jedis.hset(key.getBytes(), fields);
            jedis.expire(key, ttlSeconds);

            log.info("[SEMANTIC CACHE STORE] key={} ttl={}s question='{}'", key, ttlSeconds, question);
        } catch (Exception e) {
            log.warn("SemanticCache store failed — answer will NOT be cached: {}", e.getMessage());
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Internal helpers
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Embeds {@code text} using the configured {@link EmbeddingModel}.
     * Returns a float[] of size equal to the model's embedding dimension.
     */
    private float[] embed(String text) {
        // Spring AI's EmbeddingModel.embed(String) returns float[]
        return embeddingModel.embed(text);
    }

    private int getEmbeddingDimension() {
        if (embeddingDimension == -1) {
            embeddingDimension = embed("dimension probe").length;
        }
        return embeddingDimension;
    }

    /**
     * Converts a float[] to a little-endian byte[] as required by
     * RediSearch FLOAT32 vector fields.
     */
    private static byte[] floatsToBytes(float[] floats) {
        ByteBuffer buf = ByteBuffer.allocate(Float.BYTES * floats.length)
                .order(ByteOrder.LITTLE_ENDIAN);
        for (float f : floats) {
            buf.putFloat(f);
        }
        return buf.array();
    }
}
