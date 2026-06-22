package com.Shubham.CampusGuide.notice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class NoticeApiResponse {

    @JsonProperty("NoticeId")
    private String noticeId;

    @JsonProperty("Title")
    private String title;

    @JsonProperty("PublishedDate")
    private String publishedDate;

    @JsonProperty("NoticeData")
    private String noticeData;

    @JsonProperty("FileData")
    private String fileData;
}
