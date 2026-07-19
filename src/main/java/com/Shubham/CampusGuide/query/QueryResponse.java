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

    private boolean cacheHit;
}

