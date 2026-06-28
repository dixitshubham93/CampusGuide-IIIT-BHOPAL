package com.Shubham.CampusGuide.chat;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
public interface ChatHistoryJpaRepository extends JpaRepository<ChatMessage, String> {

   
    List<ChatMessage> findByConversationIdOrderByCreatedAtAsc(String conversationId);

    
    void deleteByConversationId(String conversationId);
}
