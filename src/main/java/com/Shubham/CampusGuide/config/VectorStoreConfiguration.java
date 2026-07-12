package com.Shubham.CampusGuide.config;

import io.qdrant.client.QdrantClient;
import io.qdrant.client.QdrantGrpcClient;
import io.qdrant.client.grpc.Collections.PayloadSchemaType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.qdrant.QdrantVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class VectorStoreConfiguration {

    @Bean
    public QdrantClient qdrantClient(
            @Value("${spring.ai.vectorstore.qdrant.host}") String host,
            @Value("${spring.ai.vectorstore.qdrant.port}") int port,
            @Value("${spring.ai.vectorstore.qdrant.api-key}") String apiKey,
            @Value("${spring.ai.vectorstore.qdrant.use-tls}") boolean useTls
    ) {
        return new QdrantClient(
                QdrantGrpcClient.newBuilder(host, port, useTls)
                        .withApiKey(apiKey)
                        .build()
        );
    }

    @Bean("faculty-collection")
    public VectorStore facultyVectorStore(QdrantClient qdrantClient, EmbeddingModel embeddingModel) {
        return QdrantVectorStore.builder(qdrantClient, embeddingModel)
                .collectionName("faculty-collection")
                .initializeSchema(true)
                .build();
    }

    @Bean("notice-collection")
    public VectorStore noticeVectorStore(QdrantClient qdrantClient, EmbeddingModel embeddingModel) {
        return QdrantVectorStore.builder(qdrantClient, embeddingModel)
                .collectionName("notice-collection")
                .initializeSchema(true)
                .build();
    }

    @Bean("scholarship-collection")
    public VectorStore scholarshipVectorStore(QdrantClient qdrantClient, EmbeddingModel embeddingModel) {
        return QdrantVectorStore.builder(qdrantClient, embeddingModel)
                .collectionName("scholarship-collection")
                .initializeSchema(true)
                .build();
    }

    @Bean("placement-collection")
    public VectorStore placementVectorStore(QdrantClient qdrantClient, EmbeddingModel embeddingModel) {
        return QdrantVectorStore.builder(qdrantClient, embeddingModel)
                .collectionName("placement-collection")
                .initializeSchema(true)
                .build();
    }

    @Bean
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
                log.info("Keyword payload index on 'url' created for faculty-collection");
            } catch (Exception e) {
                log.warn("Payload index on 'url' already exists or could not be created: {}", e.getMessage());
            }
        };
    }
}


