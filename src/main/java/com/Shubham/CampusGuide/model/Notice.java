package com.Shubham.CampusGuide.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Notice implements Resource {
    private String id;
    private String noticeId;
    private String title;
    private String publishedDate;
    private String fileData;
    private String documents;
    private ResourceType type;

    @Override
    public String getHeader() {
        return title;
    }

    @Override
    public String getUrl() {
        return fileData;
    }
}
