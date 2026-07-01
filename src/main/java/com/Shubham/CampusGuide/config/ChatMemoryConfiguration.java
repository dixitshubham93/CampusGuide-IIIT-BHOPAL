package com.Shubham.CampusGuide.config;

import com.Shubham.CampusGuide.chat.ChatHistoryRepositoryImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
@RequiredArgsConstructor
public class ChatMemoryConfiguration {

    private final ChatHistoryRepositoryImpl chatHistoryRepository;

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .maxMessages(10)                         
                .chatMemoryRepository(chatHistoryRepository) 
                .build();
    }
}
