package com.Shubham.CampusGuide.ingestion;

import com.Shubham.CampusGuide.model.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TextSplitter;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@Slf4j
public class ResourceSplitter {

    private final TextSplitter splitter = new TokenTextSplitter(
            400,
            50,
            50,
            100,
            true,
            List.of('.', '?', '!', '\n')
    );

    public List<Document> split(List<Resource> resources, List<String> texts) {
        log.info("Splitting {} resource(s) into chunks", resources.size());
        List<Document> documents = new ArrayList<>();
        for (int i = 0; i < resources.size(); i++) {
            documents.addAll(splitSingle(resources.get(i), texts.get(i)));
        }
        return documents;
    }

    private List<Document> splitSingle(Resource resource, String text) {
        Document base = Document.builder()
                .id(resource.getId())
                .text(text)
                .metadata(Map.of(
                        "header", resource.getHeader(),
                        "type", resource.getType().name(),
                        "url", resource.getUrl(),
                        "publishedDate", resource.getPublishedDate()
                ))
                .build();

        List<Document> chunks = splitter.split(List.of(base));

        List<Document> deterministicChunks = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            String chunkId = UUID.nameUUIDFromBytes(
                    (resource.getId() + "_chunk_" + i).getBytes()
            ).toString();

            deterministicChunks.add(Document.builder()
                    .id(chunkId)
                    .text(chunks.get(i).getText())
                    .metadata(chunks.get(i).getMetadata())
                    .build());
        }

        log.info("Resource '{}' produced {} chunk(s)", resource.getHeader(), deterministicChunks.size());
        return deterministicChunks;
    }
}
