package com.Shubham.CampusGuide.controller;

import com.Shubham.CampusGuide.query.QueryResponse;
import com.Shubham.CampusGuide.query.QueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/query")
public class QueryController {

    private final QueryService queryService;
    private final ChatMemoryRepository chatMemoryRepository;

    @PostMapping("/{conversationId}")
    public ResponseEntity<QueryResponse> query(
            @PathVariable String conversationId,
            @RequestBody String question,
            @RequestParam(name = "model", defaultValue = "llama-3.3-70b-versatile") String model) {
        log.info("Query received for conversationId='{}' model='{}': '{}'", conversationId, model, question);
        QueryResponse response = queryService.query(question, conversationId, model);
        log.info("Query response for conversationId='{}': '{}'", conversationId, response);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{conversationId}")
    public ResponseEntity<Void> deleteConversation(@PathVariable String conversationId) {
        log.info("Deleting conversation history for conversationId='{}'", conversationId);
        chatMemoryRepository.deleteByConversationId(conversationId);
        return ResponseEntity.noContent().build();
    }
}
