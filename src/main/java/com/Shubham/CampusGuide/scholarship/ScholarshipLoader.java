package com.Shubham.CampusGuide.scholarship;

import com.Shubham.CampusGuide.model.Resource;
import com.Shubham.CampusGuide.model.ResourceType;
import com.Shubham.CampusGuide.model.Scholarship;
import com.Shubham.CampusGuide.scholarship.dto.ScholarshipIngestionRequest;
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

/**
 * Downloads a PDF from a URL and extracts its plain text using Apache PDFBox.
 *
 * <p>Each PDF URL produces exactly one {@link Scholarship} resource.
 * The {@code content} field holds the full extracted text; chunking is
 * handled downstream by {@link com.Shubham.CampusGuide.ingestion.ResourceSplitter}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ScholarshipLoader {

    private final RestTemplate restTemplate;

    /**
     * Downloads and parses the PDF at {@code request.getPdfUrl()}.
     *
     * @param request the ingestion request containing the title and PDF URL
     * @return a singleton list containing the parsed {@link Scholarship}
     * @throws RuntimeException if the download or text extraction fails
     */
    public List<Resource> load(ScholarshipIngestionRequest request) {
        String pdfUrl = request.getPdfUrl();
        String title  = request.getTitle();

        log.info("Downloading scholarship PDF: title='{}' url='{}'", title, pdfUrl);

        try {
            // Use URI.create() instead of a raw String to prevent RestTemplate from
            // double-encoding percent-encoded characters (e.g. %20 → %2520).
            byte[] pdfBytes = restTemplate.getForObject(URI.create(pdfUrl), byte[].class);

            if (pdfBytes == null || pdfBytes.length == 0) {
                throw new RuntimeException("Empty PDF response from: " + pdfUrl);
            }

            log.info("Downloaded {} bytes for '{}'", pdfBytes.length, title);

            // Extract plain text from the PDF using PDFBox 3.x API
            String extractedText;
            try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
                PDFTextStripper stripper = new PDFTextStripper();
                // Sort by position so text reads top-to-bottom, left-to-right
                stripper.setSortByPosition(true);
                extractedText = stripper.getText(doc);
            }

            if (extractedText == null || extractedText.isBlank()) {
                log.warn("PDF '{}' produced no extractable text (may be scanned image PDF)", title);
                extractedText = "[PDF contains no extractable text — may be a scanned image]";
            }

            log.info("Extracted {} characters from '{}'", extractedText.length(), title);

            Scholarship scholarship = Scholarship.builder()
                    .id(UUID.nameUUIDFromBytes(pdfUrl.getBytes()).toString())
                    .title(title)
                    .content(extractedText)
                    .url(pdfUrl)
                    .publishedDate(LocalDate.now().toString())
                    .type(ResourceType.SCHOLARSHIP)
                    .build();

            return List.of(scholarship);

        } catch (Exception e) {
            log.error("Failed to load scholarship PDF '{}' from '{}': {}", title, pdfUrl, e.getMessage());
            throw new RuntimeException("Scholarship PDF ingestion failed for: " + pdfUrl, e);
        }
    }
}
