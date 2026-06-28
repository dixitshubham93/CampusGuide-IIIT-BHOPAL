package com.Shubham.CampusGuide.chat;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
@Slf4j
public class ChatHistoryRepositoryImpl implements ChatMemoryRepository {

    private final ChatHistoryJpaRepository jpaRepository;


    @Override
    public List<String> findConversationIds() {
        return jpaRepository.findAll()
                .stream()
                .map(ChatMessage::getConversationId)
                .distinct()
                .toList();
    }

  
    @Override
    public List<Message> findByConversationId(String conversationId) {
        log.debug("Loading chat history for conversationId='{}'", conversationId);
        return jpaRepository.findByConversationIdOrderByCreatedAtAsc(conversationId)
                .stream()
                .map(this::toMessage)
                .toList();
    }

    
    @Override
    @Transactional
    public void saveAll(String conversationId, List<Message> messages) {
        List<ChatMessage> entities = messages.stream()
                .map(msg -> toEntity(conversationId, msg))
                .toList();
        jpaRepository.saveAll(entities);
        log.debug("Saved {} message(s) to PostgreSQL for conversationId='{}'", entities.size(), conversationId);
    }


    @Override
    @Transactional
    public void deleteByConversationId(String conversationId) {
        jpaRepository.deleteByConversationId(conversationId);
        log.info("Deleted chat history for conversationId='{}'", conversationId);
    }


    private Message toMessage(ChatMessage entity) {
        return switch (entity.getRole()) {
            case "ASSISTANT" -> new AssistantMessage(entity.getContent());
            default          -> new UserMessage(entity.getContent());
        };
    }

    private ChatMessage toEntity(String conversationId, Message message) {
        String role = (message instanceof AssistantMessage) ? "ASSISTANT" : "USER";
        return ChatMessage.builder()
                .id(UUID.randomUUID().toString())
                .conversationId(conversationId)
                .role(role)
                .content(message.getText())
                .createdAt(Instant.now())
                .build();
    }
}
