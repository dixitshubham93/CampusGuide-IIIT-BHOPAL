package com.Shubham.CampusGuide.faculty.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PageDataResponse {

    @JsonProperty("Remark")
    private String remark;

    @JsonProperty("NestSubMenuCategoryName")
    private String categoryName;
}
