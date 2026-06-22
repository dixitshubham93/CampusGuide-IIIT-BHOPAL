package com.Shubham.CampusGuide.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Faculty implements Resource {
    private String id;
    private String name;
    private String designation;
    private String email;
    private String phone;
    private String qualification;
    private String experience;
    private String teaching;
    private String areaOfResearch;
    private ResourceType type;
    private String publishedDate;
    private String url;

    @Override
    public String getHeader() {
        return name;
    }
}
