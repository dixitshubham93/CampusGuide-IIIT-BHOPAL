package com.Shubham.CampusGuide.placement;

import com.Shubham.CampusGuide.model.Resource;
import com.Shubham.CampusGuide.model.ResourceType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Placement implements Resource {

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
