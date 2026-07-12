package com.Shubham.CampusGuide.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a scholarship resource loaded from a PDF file.
 * The {@code content} field holds the full text extracted from the PDF.
 */
@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Scholarship implements Resource {

    private String id;

    /** Human-readable label for this scholarship (passed in by the caller). */
    private String title;

    /** Full plain text extracted from the PDF. */
    private String content;

    /** Direct URL to the PDF file. */
    private String url;

    private String publishedDate;

    private ResourceType type;

    @Override
    public String getHeader() {
        return title;
    }
}
