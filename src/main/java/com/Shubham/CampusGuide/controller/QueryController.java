package com.Shubham.CampusGuide.controller;

import com.Shubham.CampusGuide.model.ResourceType;
import com.Shubham.CampusGuide.query.QueryResponse;
import com.Shubham.CampusGuide.query.QueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/query")
public class QueryController {

    private final QueryService queryService;

    @GetMapping
    public ResponseEntity<QueryResponse> query(
            @RequestParam String q,
            @RequestParam ResourceType type
    ) {
        log.info("Query → type: {}, question: {}", type, q);
        QueryResponse response = queryService.query(q, type);
        return ResponseEntity.ok(response);
    }
}
