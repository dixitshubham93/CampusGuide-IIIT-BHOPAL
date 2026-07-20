package com.Shubham.CampusGuide.placement;

import com.Shubham.CampusGuide.model.Resource;
import com.Shubham.CampusGuide.model.ResourceType;
import com.Shubham.CampusGuide.placement.dto.PlacementIngestionRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts a {@link PlacementIngestionRequest} into a {@link Placement} resource.
 *
 * Supports two modes:
 *  - Mode A: pdfUrl is set  → downloads the PDF and extracts text (like ScholarshipLoader).
 *            Google Drive /view links are automatically converted to direct download URLs.
 *  - Mode B: content is set → uses the plain text directly (no HTTP call needed).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PlacementLoader {

    // Matches: https://drive.google.com/file/d/<FILE_ID>/view (or /edit, /preview, etc.)
    private static final Pattern DRIVE_VIEW_PATTERN =
            Pattern.compile("https://drive\\.google\\.com/file/d/([^/]+)(/.*)?");

    private final RestTemplate restTemplate;

    public List<Resource> load(PlacementIngestionRequest request) {
        log.info("Loading placement record: title='{}'", request.getTitle());

        boolean hasPdf     = request.getPdfUrl() != null && !request.getPdfUrl().isBlank();
        boolean hasContent = request.getContent() != null && !request.getContent().isBlank();

        if (!hasPdf && !hasContent) {
            throw new IllegalArgumentException(
                    "Placement request must have either 'pdfUrl' or 'content'. Title: " + request.getTitle());
        }

        String extractedText = hasPdf ? extractFromPdf(request.getPdfUrl()) : request.getContent();
        String sourceUrl     = resolveSourceUrl(request);
        String date          = request.getPublishedDate() != null
                               ? request.getPublishedDate() : LocalDate.now().toString();

        Placement placement = Placement.builder()
                .id(UUID.nameUUIDFromBytes((request.getTitle() + sourceUrl).getBytes()).toString())
                .title(request.getTitle())
                .content(extractedText)
                .url(sourceUrl)
                .publishedDate(date)
                .type(ResourceType.PLACEMENT)
                .build();

        log.info("Placement record loaded: '{}' ({} chars)", request.getTitle(), extractedText.length());
        return List.of(placement);
    }

    // ── PDF download + extraction ──────────────────────────────────────────────

    private String extractFromPdf(String rawUrl) {
        String downloadUrl = toDirectDownloadUrl(rawUrl);
        log.info("Downloading placement PDF from: {}", downloadUrl);

        try {
            byte[] pdfBytes = restTemplate.getForObject(URI.create(downloadUrl), byte[].class);

            if (pdfBytes == null || pdfBytes.length == 0) {
                throw new RuntimeException("Empty PDF response from: " + downloadUrl);
            }
            log.info("Downloaded {} bytes", pdfBytes.length);

            String text;
            try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
                PDFTextStripper stripper = new PDFTextStripper();
                stripper.setSortByPosition(true);
                text = stripper.getText(doc);
            }

            if (text == null || text.isBlank()) {
                log.warn("PDF produced no extractable text (may be a scanned image PDF)");
                text = "[PDF contains no extractable text — may be a scanned image]";
            }

            log.info("Extracted {} characters from PDF", text.length());
            return text;

        } catch (Exception e) {
            log.error("Failed to load placement PDF '{}': {}", rawUrl, e.getMessage());
            throw new RuntimeException("Placement PDF ingestion failed for: " + rawUrl, e);
        }
    }

    // ── Google Drive URL conversion ────────────────────────────────────────────

    /**
     * Converts a Google Drive viewer/share link to a direct binary download URL.
     *
     * Input:  https://drive.google.com/file/d/FILE_ID/view
     * Output: https://drive.google.com/uc?export=download&id=FILE_ID
     *
     * Non-Drive URLs are returned as-is.
     */
    static String toDirectDownloadUrl(String url) {
        if (url == null) return url;
        Matcher m = DRIVE_VIEW_PATTERN.matcher(url.trim());
        if (m.matches()) {
            String fileId = m.group(1);
            String converted = "https://drive.google.com/uc?export=download&id=" + fileId;
            log.info("Google Drive URL converted: {} → {}", url, converted);
            return converted;
        }
        return url;
    }

    // ── Helper ─────────────────────────────────────────────────────────────────

    private String resolveSourceUrl(PlacementIngestionRequest request) {
        if (request.getSourceUrl() != null && !request.getSourceUrl().isBlank()) {
            return request.getSourceUrl();
        }
        if (request.getPdfUrl() != null && !request.getPdfUrl().isBlank()) {
            return request.getPdfUrl(); // store original view link as the source URL
        }
        return "";
    }
}
