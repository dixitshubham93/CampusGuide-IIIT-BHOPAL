package com.Shubham.CampusGuide.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Scholarship implements Resource {

    private String id;

    private String title;

    private String content;

    private String url;

    private String publishedDate;

    private ResourceType type;

    @Override
    public String getHeader() {
        return title;
    }
}
