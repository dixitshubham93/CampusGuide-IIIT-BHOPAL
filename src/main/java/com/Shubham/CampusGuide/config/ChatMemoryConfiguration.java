package com.Shubham.CampusGuide.config;

import com.Shubham.CampusGuide.chat.ChatHistoryRepositoryImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures ChatMemory backed by PostgreSQL via ChatHistoryRepositoryImpl.
 *
 * MessageWindowChatMemory keeps a sliding window of the last maxMessages
 * per conversationId. The actual data lives permanently in PostgreSQL —
 * chat history survives server restarts.
 */
@Configuration
@RequiredArgsConstructor
public class ChatMemoryConfiguration {

    private final ChatHistoryRepositoryImpl chatHistoryRepository;

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .maxMessages(10)                          // sliding window: keep last 10 messages
                .chatMemoryRepository(chatHistoryRepository) // backed by PostgreSQL
                .build();
    }
}
