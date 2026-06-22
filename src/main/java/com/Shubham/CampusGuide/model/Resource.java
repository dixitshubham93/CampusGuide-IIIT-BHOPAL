package com.Shubham.CampusGuide.model;

public interface Resource {
    String getId();
    String getHeader();
    ResourceType getType();
    String getPublishedDate();
    String getUrl();
}
