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

  
    private volatile int embeddingDimension = -1;

    public SemanticCacheService(JedisPooled jedis, EmbeddingModel embeddingModel) {
        this.jedis = jedis;
        this.embeddingModel = embeddingModel;
    }

    @Bean
    public ApplicationRunner ensureSemanticCacheIndex() {
        return args -> {
            try {
               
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

    public Optional<String> checkCache(String question) {
        try {
            float[] queryVec = embed(question);
            byte[] queryVecBytes = floatsToBytes(queryVec);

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

   
    private float[] embed(String text) {
        return embeddingModel.embed(text);
    }

    private int getEmbeddingDimension() {
        if (embeddingDimension == -1) {
            embeddingDimension = embed("dimension probe").length;
        }
        return embeddingDimension;
    }

   
    private static byte[] floatsToBytes(float[] floats) {
        ByteBuffer buf = ByteBuffer.allocate(Float.BYTES * floats.length)
                .order(ByteOrder.LITTLE_ENDIAN);
        for (float f : floats) {
            buf.putFloat(f);
        }
        return buf.array();
    }
}
