package com.Shubham.CampusGuide.query;

import com.Shubham.CampusGuide.model.ResourceType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

@Service
@Slf4j
public class QueryRouterService {

    private final ChatModel chatModel;

    @Value("classpath:/prompts/query_classifier_prompt.st")
    private Resource classifierPromptResource;

    public QueryRouterService(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    public Set<ResourceType> route(String rewrittenQuery, String selectedModel) {
        log.info("Classifying query: '{}'", rewrittenQuery);
        try {
            String systemPrompt = new String(
                    classifierPromptResource.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );
            ChatClient chatClient = ChatClient.builder(chatModel)
                    .defaultOptions(ChatOptions.builder().model(selectedModel).build())
                    .build();
            String rawResponse = chatClient.prompt()
                    .system(systemPrompt)
                    .user(rewrittenQuery)
                    .call()
                    .content();
            log.info("Classifier raw response: '{}'", rawResponse);
            return parse(rawResponse);
        } catch (Exception e) {
            log.error("Classifier failed, falling back to all collections: {}", e.getMessage());
            return fallback();
        }
    }

  
    private Set<ResourceType> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            log.warn("Classifier returned empty response, using fallback");
            return fallback();
        }
        Set<ResourceType> result = new HashSet<>();
        for (String token : raw.split(",")) {
            try {
                result.add(ResourceType.valueOf(token.trim().toUpperCase()));
            } catch (IllegalArgumentException ignored) {
                log.warn("Unknown category token: '{}'", token.trim());
            }
        }
        if (result.isEmpty()) {
            log.warn("No valid categories parsed, using fallback");
            return fallback();
        }
        return result;
    }

    private Set<ResourceType> fallback() {
        return Set.of(ResourceType.FACULTY, ResourceType.NOTICE,
                      ResourceType.SCHOLARSHIP, ResourceType.PLACEMENT);
    }
}
