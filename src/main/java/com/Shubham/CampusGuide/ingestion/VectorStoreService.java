package com.Shubham.CampusGuide.ingestion;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class VectorStoreService {

    @Autowired
    private Map<String, VectorStore> vectorStores;

    public void storeAll(List<Document> docs) {
        if (docs.isEmpty()) {
            log.warn("No documents to store, skipping.");
            return;
        }
        String type = (String) docs.getFirst().getMetadata().get("type");
        String collectionName = resolveCollection(type);
        log.info("Storing {} chunk(s) into collection: {}", docs.size(), collectionName);
        vectorStores.get(collectionName).add(docs);
    }

    private String resolveCollection(String type) {
        return switch (type) {
            case "FACULTY" -> "faculty-collection";
            case "NOTICE" -> "notice-collection";
            case "SCHOLARSHIP" -> "scholarship-collection";
            case "PLACEMENT" -> "placement-collection";
            default -> throw new IllegalArgumentException("Unknown resource type: " + type);
        };
    }
}
