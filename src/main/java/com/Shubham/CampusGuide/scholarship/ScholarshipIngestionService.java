package com.Shubham.CampusGuide.scholarship;

import com.Shubham.CampusGuide.ingestion.AbstractIngestionTemplate;
import com.Shubham.CampusGuide.ingestion.ResourceSplitter;
import com.Shubham.CampusGuide.ingestion.VectorStoreService;
import com.Shubham.CampusGuide.model.Resource;
import com.Shubham.CampusGuide.scholarship.dto.ScholarshipIngestionRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Orchestrates end-to-end scholarship PDF ingestion.
 *
 * <p>Extends {@link AbstractIngestionTemplate} which handles the
 * split → embed → store pipeline automatically.
 * This service only provides the scholarship-specific load + transform steps.
 *
 * <p>Trigger via:
 * <ul>
 *   <li>{@code POST /admin/ingest/scholarship} — single PDF</li>
 *   <li>{@code POST /admin/ingest/scholarship/bulk} — list of PDFs</li>
 * </ul>
 */
@Service
@Slf4j
public class ScholarshipIngestionService
        extends AbstractIngestionTemplate<ScholarshipIngestionRequest> {

    private final ScholarshipLoader scholarshipLoader;
    private final ScholarshipTransformer scholarshipTransformer;

    public ScholarshipIngestionService(
            ScholarshipLoader scholarshipLoader,
            ScholarshipTransformer scholarshipTransformer,
            ResourceSplitter resourceSplitter,
            VectorStoreService vectorStoreService
    ) {
        super(resourceSplitter, vectorStoreService);
        this.scholarshipLoader     = scholarshipLoader;
        this.scholarshipTransformer = scholarshipTransformer;
    }

    @Override
    protected List<Resource> load(ScholarshipIngestionRequest request) {
        return scholarshipLoader.load(request);
    }

    @Override
    protected List<String> transform(List<Resource> resources) {
        return scholarshipTransformer.transform(resources);
    }

    /**
     * Ingests multiple scholarship PDFs in sequence.
     * Failed PDFs are logged and skipped — bulk ingestion continues.
     *
     * @param requests list of scholarship ingestion requests
     */
    public void ingestAll(List<ScholarshipIngestionRequest> requests) {
        log.info("Starting bulk scholarship ingestion: {} PDF(s)", requests.size());
        int success = 0;
        int failed  = 0;

        for (ScholarshipIngestionRequest request : requests) {
            try {
                ingest(request);
                success++;
            } catch (Exception e) {
                log.error("Skipping scholarship '{}' due to error: {}",
                        request.getTitle(), e.getMessage());
                failed++;
            }
        }

        log.info("Bulk scholarship ingestion complete. Success: {}, Failed: {}", success, failed);
    }
}
