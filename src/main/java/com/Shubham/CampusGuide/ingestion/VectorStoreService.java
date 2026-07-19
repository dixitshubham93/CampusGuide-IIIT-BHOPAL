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
        log.info("Storing {} chunk(s) into collection '{}' — calling embedding model now...", docs.size(), collectionName);

        VectorStore store = vectorStores.get(collectionName);
        if (store == null) {
            throw new IllegalStateException(
                "No VectorStore bean found for collection: '" + collectionName + "'. " +
                "Check VectorStoreConfiguration — bean name must match the collection name."
            );
        }

        try {
            store.add(docs);
            log.info("Successfully stored {} chunk(s) into Qdrant collection '{}'", docs.size(), collectionName);
        } catch (Exception e) {
          
            log.error(
                "FAILED to store {} chunk(s) into Qdrant collection '{}'. " +
                "Common causes: wrong embedding model property key, invalid API key, Qdrant not reachable. " +
                "Error: {}",
                docs.size(), collectionName, e.getMessage(), e
            );
            throw new IllegalStateException(
                "Ingestion failed while writing to Qdrant collection '" + collectionName + "': " + e.getMessage(), e
            );
        }
    }

    private String resolveCollection(String type) {
        return switch (type) {
            case "FACULTY"     -> "faculty-collection";
            case "NOTICE"      -> "notice-collection";
            case "SCHOLARSHIP" -> "scholarship-collection";
            case "PLACEMENT"   -> "placement-collection";
            default -> throw new IllegalArgumentException("Unknown resource type: " + type);
        };
    }
}
