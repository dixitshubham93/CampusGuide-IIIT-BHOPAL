package com.Shubham.CampusGuide.notice;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class NoticeIngestionScheduler {

    private final NoticeIngestionService noticeIngestionService;

    /**
     * Triggers notice ingestion every 6 hours.
     * Also runs once on startup (initialDelay = 0).
     */
    @Scheduled(initialDelay = 6 * 60 * 60 * 1000, fixedRate = 6 * 60 * 60 * 1000)
    public void scheduleNoticeIngestion() {
        log.info("Scheduled notice ingestion triggered");
        try {
            noticeIngestionService.ingestAll();
            log.info("Scheduled notice ingestion completed successfully");
        } catch (Exception e) {
            log.error("Scheduled notice ingestion failed: {}", e.getMessage(), e);
        }
    }
}
