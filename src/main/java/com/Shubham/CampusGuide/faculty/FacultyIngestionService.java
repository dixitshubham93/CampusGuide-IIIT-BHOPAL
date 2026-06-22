package com.Shubham.CampusGuide.faculty;

import com.Shubham.CampusGuide.ingestion.AbstractIngestionTemplate;
import com.Shubham.CampusGuide.ingestion.ResourceSplitter;
import com.Shubham.CampusGuide.ingestion.VectorStoreService;
import com.Shubham.CampusGuide.model.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class FacultyIngestionService extends AbstractIngestionTemplate<String> {

    private final FacultyProfileLoader profileLoader;
    private final FacultyTransformer transformer;
    private final FacultyDiscoveryLoader discoveryLoader;

    public FacultyIngestionService(
            FacultyProfileLoader profileLoader,
            FacultyTransformer transformer,
            FacultyDiscoveryLoader discoveryLoader,
            ResourceSplitter resourceSplitter,
            VectorStoreService vectorStoreService
    ) {
        super(resourceSplitter, vectorStoreService);
        this.profileLoader = profileLoader;
        this.transformer = transformer;
        this.discoveryLoader = discoveryLoader;
    }

    @Override
    protected List<Resource> load(String url) {
        return profileLoader.load(url);
    }

    @Override
    protected List<String> transform(List<Resource> resources) {
        return transformer.transform(resources);
    }

    public void ingestCategory(FacultyCategory category) {
        log.info("Starting bulk ingestion for category: {}", category);
        List<String> urls = discoveryLoader.discoverProfileUrls(category);
        log.info("Discovered {} profile URLs for category: {}", urls.size(), category);

        int success = 0;
        int failed = 0;

        for (String url : urls) {
            try {
                ingest(url);
                success++;
            } catch (Exception e) {
                log.error("Skipping URL due to error: {} — {}", url, e.getMessage());
                failed++;
            }
        }

        log.info("Bulk ingestion done for {}. Success: {}, Failed: {}", category, success, failed);
    }
}
