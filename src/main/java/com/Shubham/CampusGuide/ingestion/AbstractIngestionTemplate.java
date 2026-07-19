package com.Shubham.CampusGuide.ingestion;

import com.Shubham.CampusGuide.model.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;

import java.util.List;

@Slf4j
@RequiredArgsConstructor
public abstract class AbstractIngestionTemplate<T> {

    private final ResourceSplitter resourceSplitter;
    private final VectorStoreService vectorStoreService;

    
    public final void ingest(T input) {
        log.info("Ingestion started for: {}", input);

        List<Resource> resources = load(input);
        if (resources == null || resources.isEmpty()) {
            log.warn("No resources found for input: {}", input);
            return;
        }

        List<String> texts = transform(resources);
        List<Document> docs = resourceSplitter.split(resources, texts);

      
        vectorStoreService.storeAll(docs);

        log.info("Ingestion complete. Stored {} chunks for: {}", docs.size(), input);
    }

    protected abstract List<Resource> load(T input);

    protected abstract List<String> transform(List<Resource> resources);
}
