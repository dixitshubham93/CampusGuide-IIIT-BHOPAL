package com.Shubham.CampusGuide.scholarship.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for ingesting a single scholarship PDF.
 *
 * <p>Example JSON:
 * <pre>
 * {
 *   "title": "National Scholarship Portal 2024-25",
 *   "pdfUrl": "https://iiitbhopal.ac.in/.../scholarship.pdf"
 * }
 * </pre>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ScholarshipIngestionRequest {

    /** Human-readable name for this scholarship (used as the document header). */
    private String title;

    /** Publicly accessible URL pointing to the PDF file. */
    private String pdfUrl;
}
