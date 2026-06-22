package com.Shubham.CampusGuide.config;

import io.qdrant.client.QdrantClient;
import io.qdrant.client.QdrantGrpcClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.qdrant.QdrantVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
}

