package com.Shubham.CampusGuide.controller;

import com.Shubham.CampusGuide.query.QueryResponse;
import com.Shubham.CampusGuide.query.QueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/query")
public class QueryController {

    private final QueryService queryService;

    @PostMapping("/{conversationId}")
    public ResponseEntity<QueryResponse> query(
            @PathVariable String conversationId,
            @RequestBody String question) {
        log.info("Query received for conversationId='{}': '{}'", conversationId, question);
        QueryResponse response = queryService.query(question, conversationId);
        log.info("Query response for conversationId='{}': '{}'", conversationId, response);
        return ResponseEntity.ok(response);
    }
}
