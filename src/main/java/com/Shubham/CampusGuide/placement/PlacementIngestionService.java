package com.Shubham.CampusGuide.placement;

import com.Shubham.CampusGuide.ingestion.AbstractIngestionTemplate;
import com.Shubham.CampusGuide.ingestion.ResourceSplitter;
import com.Shubham.CampusGuide.ingestion.VectorStoreService;
import com.Shubham.CampusGuide.model.Resource;
import com.Shubham.CampusGuide.placement.dto.PlacementIngestionRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Orchestrates end-to-end placement data ingestion.
 *
 * Extends {@link AbstractIngestionTemplate} which handles the
 * split → embed → store pipeline automatically.
 * This service only provides the placement-specific load + transform steps.
 *
 * Trigger via:
 *   POST /admin/ingest/placement        — single record
 *   POST /admin/ingest/placement/bulk   — multiple records
 */
@Service
@Slf4j
public class PlacementIngestionService
        extends AbstractIngestionTemplate<PlacementIngestionRequest> {

    private final PlacementLoader placementLoader;
    private final PlacementTransformer placementTransformer;

    public PlacementIngestionService(
            PlacementLoader placementLoader,
            PlacementTransformer placementTransformer,
            ResourceSplitter resourceSplitter,
            VectorStoreService vectorStoreService
    ) {
        super(resourceSplitter, vectorStoreService);
        this.placementLoader      = placementLoader;
        this.placementTransformer = placementTransformer;
    }

    @Override
    protected List<Resource> load(PlacementIngestionRequest request) {
        return placementLoader.load(request);
    }

    @Override
    protected List<String> transform(List<Resource> resources) {
        return placementTransformer.transform(resources);
    }

    /**
     * Ingests multiple placement records in sequence.
     * Failed records are logged and skipped — bulk ingestion continues.
     */
    public void ingestAll(List<PlacementIngestionRequest> requests) {
        log.info("Starting bulk placement ingestion: {} record(s)", requests.size());
        int success = 0;
        int failed  = 0;

        for (PlacementIngestionRequest request : requests) {
            try {
                ingest(request);
                success++;
            } catch (Exception e) {
                log.error("Skipping placement record '{}' due to error: {}",
                        request.getTitle(), e.getMessage());
                failed++;
            }
        }

        log.info("Bulk placement ingestion complete. Success: {}, Failed: {}", success, failed);
    }
}
