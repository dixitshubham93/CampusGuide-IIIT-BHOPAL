package com.Shubham.CampusGuide.query;

import com.Shubham.CampusGuide.model.ResourceType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class QueryService {

    private static final String SYSTEM_PROMPT = """
            You are a helpful assistant for IIIT Bhopal (Indian Institute of Information Technology Bhopal).
            Answer the user's question based ONLY on the provided context information.
            If the answer cannot be found in the context, respond with: "I don't have that information in my current knowledge base."
            Do not make up or infer anything not explicitly stated in the context.
            Be concise, accurate, and direct.
            """;

    private final ChatClient chatClient;
    private final Map<String, VectorStore> vectorStores;

    public QueryService(ChatClient.Builder chatClientBuilder, Map<String, VectorStore> vectorStores) {
        this.chatClient = chatClientBuilder.build();
        this.vectorStores = vectorStores;
    }

    public QueryResponse query(String question, ResourceType type) {
        String collectionName = resolveCollection(type);
        VectorStore store = vectorStores.get(collectionName);

        log.info("Searching '{}' for: {}", collectionName, question);

        List<Document> relevantDocs = store.similaritySearch(
                SearchRequest.builder()
                        .query(question)
                        .topK(5)
                        .similarityThreshold(0.4)
                        .build()
        );

        log.info("Retrieved {} relevant chunks", relevantDocs.size());

        if (relevantDocs.isEmpty()) {
            return QueryResponse.builder()
                    .question(question)
                    .answer("I don't have relevant information to answer this question.")
                    .sources(List.of())
                    .build();
        }

        String context = buildContext(relevantDocs);
        String answer = callLlm(question, context);
        List<QueryResponse.Source> sources = buildSources(relevantDocs);

        return QueryResponse.builder()
                .question(question)
                .answer(answer)
                .sources(sources)
                .build();
    }

    private String buildContext(List<Document> docs) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < docs.size(); i++) {
            sb.append("[").append(i + 1).append("]\n")
              .append(docs.get(i).getText())
              .append("\n\n");
        }
        return sb.toString();
    }

    private String callLlm(String question, String context) {
        String userMessage = "Context:\n" + context + "\nQuestion: " + question;
        return chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(userMessage)
                .call()
                .content();
    }

    private List<QueryResponse.Source> buildSources(List<Document> docs) {
        return docs.stream()
                .map(doc -> {
                    String text = doc.getText();
                    String snippet = text.length() > 150
                            ? text.substring(0, 150) + "..."
                            : text;
                    return QueryResponse.Source.builder()
                            .header((String) doc.getMetadata().get("header"))
                            .url((String) doc.getMetadata().get("url"))
                            .publishedDate((String) doc.getMetadata().get("publishedDate"))
                            .snippet(snippet)
                            .build();
                })
                .toList();
    }

    private String resolveCollection(ResourceType type) {
        return switch (type) {
            case FACULTY -> "faculty-collection";
            case NOTICE -> "notice-collection";
            case SCHOLARSHIP -> "scholarship-collection";
            case PLACEMENT -> "placement-collection";
        };
    }
}
