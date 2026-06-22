package com.Shubham.CampusGuide.notice;

import com.Shubham.CampusGuide.ingestion.AbstractIngestionTemplate;
import com.Shubham.CampusGuide.ingestion.ResourceSplitter;
import com.Shubham.CampusGuide.ingestion.VectorStoreService;
import com.Shubham.CampusGuide.model.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class NoticeIngestionService extends AbstractIngestionTemplate<String> {

    private static final String NOTICE_API_URL =
            "https://iiitbhopal.ac.in/api/CMSData/GetNoticeData1?Category=Notice";

    private final NoticeLoader noticeLoader;
    private final NoticeTransformer noticeTransformer;

    public NoticeIngestionService(
            NoticeLoader noticeLoader,
            NoticeTransformer noticeTransformer,
            ResourceSplitter resourceSplitter,
            VectorStoreService vectorStoreService
    ) {
        super(resourceSplitter, vectorStoreService);
        this.noticeLoader = noticeLoader;
        this.noticeTransformer = noticeTransformer;
    }

    @Override
    protected List<Resource> load(String apiUrl) {
        return noticeLoader.load(apiUrl);
    }

    @Override
    protected List<String> transform(List<Resource> resources) {
        return noticeTransformer.transform(resources);
    }

    public void ingestAll() {
        log.info("Starting full notice ingestion from IIIT CMS API");
        ingest(NOTICE_API_URL);
    }
}
