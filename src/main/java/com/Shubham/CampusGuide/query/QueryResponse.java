package com.Shubham.CampusGuide.query;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class QueryResponse {

    private String question;
    private String answer;
    private List<Source> sources;

    @Builder
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Source {
        private String header;
        private String url;
        private String publishedDate;
        private String snippet;
    }
}
