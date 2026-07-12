package com.Shubham.CampusGuide.query;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class QueryResponse {

    private String conversationId;
    private String question;
    private String answer;

    /** True when the answer was served from the Redis semantic cache (no LLM call made). */
    private boolean cacheHit;
}

