package com.Shubham.CampusGuide.config;

import io.qdrant.client.QdrantClient;
import io.qdrant.client.QdrantGrpcClient;
import io.qdrant.client.grpc.Collections.Distance;
import io.qdrant.client.grpc.Collections.PayloadSchemaType;
import io.qdrant.client.grpc.Collections.VectorParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.qdrant.QdrantVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.core.annotation.Order;

import java.util.List;

@Slf4j
@Configuration
public class VectorStoreConfiguration {

    private static final List<String> ALL_COLLECTIONS = List.of(
            "faculty-collection",
            "notice-collection",
            "scholarship-collection",
            "placement-collection"
    );

    @Bean
    public QdrantClient qdrantClient(
            @Value("${spring.ai.vectorstore.qdrant.host}") String host,
            @Value("${spring.ai.vectorstore.qdrant.port}") int port,
            @Value("${spring.ai.vectorstore.qdrant.api-key:}") String apiKey,
            @Value("${spring.ai.vectorstore.qdrant.use-tls}") boolean useTls
    ) {
        QdrantGrpcClient.Builder builder = QdrantGrpcClient.newBuilder(host, port, useTls);
        if (apiKey != null && !apiKey.isBlank()) {
            builder.withApiKey(apiKey);
        }
        return new QdrantClient(builder.build());
    }


    @Bean("faculty-collection")
    public VectorStore facultyVectorStore(QdrantClient qdrantClient, EmbeddingModel embeddingModel) {
        return QdrantVectorStore.builder(qdrantClient, embeddingModel)
                .collectionName("faculty-collection")
                .initializeSchema(false)   
                .build();
    }

    @Bean("notice-collection")
    public VectorStore noticeVectorStore(QdrantClient qdrantClient, EmbeddingModel embeddingModel) {
        return QdrantVectorStore.builder(qdrantClient, embeddingModel)
                .collectionName("notice-collection")
                .initializeSchema(false)
                .build();
    }

    @Bean("scholarship-collection")
    public VectorStore scholarshipVectorStore(QdrantClient qdrantClient, EmbeddingModel embeddingModel) {
        return QdrantVectorStore.builder(qdrantClient, embeddingModel)
                .collectionName("scholarship-collection")
                .initializeSchema(false)
                .build();
    }

    @Bean("placement-collection")
    public VectorStore placementVectorStore(QdrantClient qdrantClient, EmbeddingModel embeddingModel) {
        return QdrantVectorStore.builder(qdrantClient, embeddingModel)
                .collectionName("placement-collection")
                .initializeSchema(false)
                .build();
    }

   
    @Bean
    @Order(1)  
    public ApplicationRunner ensureCollectionsExist(QdrantClient qdrantClient, EmbeddingModel embeddingModel) {
        return args -> {
            int dim;
            try {
                dim = embeddingModel.embed("dimension probe").length;
                log.info("Embedding dimension resolved: {} — ensuring Qdrant collections exist", dim);
            } catch (Exception e) {
                log.error("Cannot resolve embedding dimension — Qdrant collection setup aborted: {}", e.getMessage(), e);
                return;
            }

            List<String> existing;
            try {
                existing = qdrantClient.listCollectionsAsync().get();
                log.info("Existing Qdrant collections: {}", existing);
            } catch (Exception e) {
                log.error("Cannot list Qdrant collections — setup aborted: {}", e.getMessage(), e);
                return;
            }

            for (String name : ALL_COLLECTIONS) {
                if (existing.contains(name)) {
                    log.info("Collection '{}' already exists — skipping creation", name);
                    continue;
                }
                try {
                    qdrantClient.createCollectionAsync(
                            name,
                            VectorParams.newBuilder()
                                    .setSize(dim)
                                    .setDistance(Distance.Cosine)
                                    .build()
                    ).get();
                    log.info("Created Qdrant collection '{}' (dim={}, distance=COSINE)", name, dim);
                } catch (Exception e) {
                    log.error("Failed to create Qdrant collection '{}': {}", name, e.getMessage(), e);
                }
            }
        };
    }

   
    @Bean
    @Order(2) 
    public ApplicationRunner ensureFacultyUrlIndex(QdrantClient qdrantClient) {
        return args -> {
            try {
                qdrantClient.createPayloadIndexAsync(
                        "faculty-collection",
                        "url",
                        PayloadSchemaType.Keyword,
                        null,
                        null,
                        null,
                        null
                ).get();
                log.info("Keyword payload index on 'url' created/verified for faculty-collection");
            } catch (Exception e) {
                
                log.warn("Payload index on 'url' already exists or could not be created: {}", e.getMessage());
            }
        };
    }
}
