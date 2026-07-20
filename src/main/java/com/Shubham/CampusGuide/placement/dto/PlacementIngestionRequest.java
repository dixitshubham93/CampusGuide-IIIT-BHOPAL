package com.Shubham.CampusGuide.placement.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for ingesting a single placement record.
 *
 * Supports two modes — use ONE of them:
 *
 * Mode A — plain text (paste data directly):
 * {
 *   "title": "IIIT Bhopal Placement Statistics 2021-2026",
 *   "content": "Batch 2025: 142 placed ...",
 *   "sourceUrl": "https://iiitbhopal.ac.in/tnp",
 *   "publishedDate": "2026-07-03"
 * }
 *
 * Mode B — PDF URL (Google Drive or direct link):
 * {
 *   "title": "IIIT Bhopal Placement Report",
 *   "pdfUrl": "https://drive.google.com/file/d/FILE_ID/view"
 * }
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PlacementIngestionRequest {

    /** Human-readable title (used as the document header). */
    private String title;

    /** Mode A: plain-text content to embed directly. */
    private String content;

    /** Mode B: URL to a PDF file. Google Drive /view links are auto-converted to direct download. */
    private String pdfUrl;

    /** Reference URL or source identifier. */
    private String sourceUrl;

    /** Date of the data in YYYY-MM-DD format. */
    private String publishedDate;
}
