package com.Shubham.CampusGuide.query;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
public class QueryRewriterService {

    private final ChatClient chatClient;

    @Value("classpath:/prompts/query_rewriter_prompt.st")
    private Resource rewriterPromptResource;

    public QueryRewriterService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

   
    public String rewrite(String rawQuery) {
        log.info("Rewriting query: '{}'", rawQuery);
        try {
            String prompt = PromptTemplate.builder()
                    .resource(rewriterPromptResource)
                    .variables(Map.of("query", rawQuery))
                    .build()
                    .render();

            String rewritten = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();

            if (rewritten == null || rewritten.isBlank()) {
                log.warn("Rewriter returned blank — using original query");
                return rawQuery;
            }

            String cleaned = rewritten.trim();
            log.info("Rewritten query: '{}'", cleaned);
            return cleaned;

        } catch (Exception e) {
            log.error("Query rewriter failed — falling back to original: {}", e.getMessage());
            return rawQuery;
        }
    }
}
