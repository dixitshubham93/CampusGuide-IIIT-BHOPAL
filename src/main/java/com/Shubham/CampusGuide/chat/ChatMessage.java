package com.Shubham.CampusGuide.chat;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
    name = "chat_history",
    indexes = @Index(name = "idx_conversation_id", columnList = "conversation_id")
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {

    @Id
    @Column(nullable = false, updatable = false)
    private String id;

    @Column(name = "conversation_id", nullable = false)
    private String conversationId;

    
    @Column(nullable = false)
    private String role;

   
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
