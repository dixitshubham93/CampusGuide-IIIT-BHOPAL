package com.Shubham.CampusGuide.query;

import com.Shubham.CampusGuide.cache.SemanticCacheService;
import com.Shubham.CampusGuide.model.ResourceType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class QueryService {

    private final ChatClient.Builder chatClientBuilder;
    private final ChatModel chatModel;
    private final Map<String, VectorStore> vectorStores;
    private final QueryRouterService queryRouterService;
    private final QueryRewriterService queryRewriterService;
    private final ChatMemory chatMemory;
    private final SemanticCacheService semanticCacheService;
    private final ProviderGuard providerGuard;

    @Value("${chat-history.max-messages:5}")
    private int maxChatHistory;

    @Value("classpath:/prompts/final_query_system_prompt.st")
    private Resource systemPromptResource;

    public QueryService(
            ChatClient.Builder chatClientBuilder,
            ChatModel chatModel,
            Map<String, VectorStore> vectorStores,
            QueryRouterService queryRouterService,
            QueryRewriterService queryRewriterService,
            ChatMemory chatMemory,
            SemanticCacheService semanticCacheService,
            ProviderGuard providerGuard
    ) {
        this.chatClientBuilder = chatClientBuilder;
        this.chatModel = chatModel;
        this.vectorStores = vectorStores;
        this.queryRouterService = queryRouterService;
        this.queryRewriterService = queryRewriterService;
        this.chatMemory = chatMemory;
        this.semanticCacheService = semanticCacheService;
        this.providerGuard = providerGuard;
    }

    public QueryResponse query(String question, String conversationId, String selectedModel) {

       
        if (providerGuard.isWrongProvider(selectedModel)) {
            String requestedProvider = providerGuard.resolveProviderForModel(selectedModel);
            String msg = providerGuard.buildQuotaMessage(requestedProvider);
            log.warn("[PROVIDER MISMATCH] model='{}' belongs to '{}' but active profile is '{}' — returning quota message",
                    selectedModel, requestedProvider, providerGuard.getActiveProvider());
            return QueryResponse.builder()
                    .conversationId(conversationId)
                    .question(question)
                    .answer(msg)
                    .cacheHit(false)
                    .build();
        }

        Optional<String> cached = semanticCacheService.checkCache(question);
        if (cached.isPresent()) {
            log.info("[CACHE HIT] Returning cached answer for question: '{}'", question);
            return QueryResponse.builder()
                    .conversationId(conversationId)
                    .question(question)
                    .answer(cached.get())
                    .cacheHit(true)
                    .build();
        }
        log.info("[CACHE MISS] Running full pipeline for question: '{}' with model: '{}'", question, selectedModel);

        String rewrittenQuery = queryRewriterService.rewrite(question, selectedModel);

        Set<ResourceType> types = queryRouterService.route(rewrittenQuery, selectedModel);
        log.info("Query routed to collections: {}", types);

        List<Document> allDocs = new ArrayList<>();
        for (ResourceType type : types) {
            String collectionName = resolveCollection(type);
            VectorStore store = vectorStores.get(collectionName);

            if (store == null) {
                log.warn("No vector store found for: {}", collectionName);
                continue;
            }

            List<Document> docs = store.similaritySearch(
                    SearchRequest.builder()
                            .query(rewrittenQuery)
                            .topK(3)
                            .similarityThreshold(0.4)
                            .build()
            );
            log.info("'{}' returned {} chunk(s)", collectionName, docs.size());

            if (type == ResourceType.FACULTY && !docs.isEmpty()) {
                Set<String> urls = docs.stream()
                        .map(doc -> (String) doc.getMetadata().get("url"))
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());

                Set<String> seenIds = new HashSet<>();
                List<Document> expandedDocs = new ArrayList<>();

                for (String url : urls) {
                    List<Document> allChunks = store.similaritySearch(
                            SearchRequest.builder()
                                    .query(rewrittenQuery)
                                    .topK(50)
                                    .similarityThreshold(0.0)
                                    .filterExpression("url == '" + url + "'")
                                    .build()
                    );
                    for (Document chunk : allChunks) {
                        if (seenIds.add(chunk.getId())) {
                            expandedDocs.add(chunk);
                        }
                    }
                }

                log.info("Faculty expanded to {} chunk(s) across {} profile URL(s)", expandedDocs.size(), urls.size());
                allDocs.addAll(expandedDocs);
            } else {
                allDocs.addAll(docs);
            }
        }

        if (allDocs.isEmpty()) {
            String noInfoAnswer = "I don't have relevant information to answer this question.";
            saveToMemory(conversationId, question, noInfoAnswer);
            return QueryResponse.builder()
                    .conversationId(conversationId)
                    .question(question)
                    .answer(noInfoAnswer)
                    .build();
        }

        String contextBlock = buildContext(allDocs);
        log.info("Full context sent to LLM for conversationId='{}':\n{}", conversationId, contextBlock);

        String chatHistoryBlock = buildChatHistory(conversationId);

        String systemPrompt = PromptTemplate.builder()
                .resource(systemPromptResource)
                .variables(Map.of(
                        "available-information", contextBlock,
                        "chat-history", chatHistoryBlock,
                        "question", rewrittenQuery
                ))
                .build()
                .render();

       
        ChatClient chatClient = ChatClient.builder(chatModel)
                .defaultOptions(
                        ChatOptions.builder()
                                .model(selectedModel)
                                .build()
                )
                .build();

        log.info("Calling LLM model='{}' for conversationId='{}' | original='{}' | rewritten='{}'",
                selectedModel, conversationId, question, rewrittenQuery);

        // ── Guard B: quota / rate-limit exception ────────────────────────────
        // If the active provider's API throws a quota error, return the friendly
        // switch message instead of propagating the raw exception.
        String answer;
        try {
            answer = chatClient.prompt()
                    .system(systemPrompt)
                    .user(rewrittenQuery)
                    .call()
                    .content();
        } catch (Exception e) {
            if (providerGuard.isQuotaException(e)) {
                String msg = providerGuard.buildQuotaMessage(providerGuard.getActiveProvider());
                log.warn("[QUOTA EXCEEDED] model='{}' — returning quota message. Cause: {}",
                        selectedModel, e.getMessage());
                return QueryResponse.builder()
                        .conversationId(conversationId)
                        .question(question)
                        .answer(msg)
                        .cacheHit(false)
                        .build();
            }
            throw e;
        }

        saveToMemory(conversationId, question, answer);

        semanticCacheService.putCache(question, answer);

        return QueryResponse.builder()
                .conversationId(conversationId)
                .question(question)
                .answer(answer)
                .cacheHit(false)
                .build();
    }

    private String buildChatHistory(String conversationId) {
        List<Message> messages = chatMemory.get(conversationId);

        if (messages == null || messages.isEmpty()) {
            return "No previous conversation.";
        }

        int fromIndex = Math.max(0, messages.size() - maxChatHistory);
        List<Message> recentMessages = messages.subList(fromIndex, messages.size());

        return recentMessages.stream()
                .map(msg -> {
                    String role = (msg instanceof AssistantMessage) ? "Assistant" : "Student";
                    return role + ": " + msg.getText();
                })
                .collect(Collectors.joining("\n\n"));
    }

    private void saveToMemory(String conversationId, String question, String answer) {
        chatMemory.add(conversationId, List.of(
                new UserMessage(question),
                new AssistantMessage(answer)
        ));
        log.info("Saved Q&A to memory for conversationId='{}'", conversationId);
    }

    private String buildContext(List<Document> docs) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < docs.size(); i++) {
            sb.append("[").append(i + 1).append("]\n");

            String facultyName = (String) docs.get(i).getMetadata().get("facultyName");
            if (facultyName != null && !facultyName.isBlank()) {
                sb.append("Faculty Name: ").append(facultyName).append("\n");
            }

            sb.append(docs.get(i).getText())
              .append("\n\n");
        }
        return sb.toString();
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
