package com.Shubham.CampusGuide.controller;

import com.Shubham.CampusGuide.faculty.FacultyCategory;
import com.Shubham.CampusGuide.faculty.FacultyIngestionService;
import com.Shubham.CampusGuide.notice.NoticeIngestionService;
import com.Shubham.CampusGuide.placement.PlacementIngestionService;
import com.Shubham.CampusGuide.placement.dto.PlacementIngestionRequest;
import com.Shubham.CampusGuide.scholarship.ScholarshipIngestionService;
import com.Shubham.CampusGuide.scholarship.dto.ScholarshipIngestionRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/admin/ingest")
public class IngestionController {

    private final FacultyIngestionService facultyIngestionService;
    private final NoticeIngestionService noticeIngestionService;
    private final ScholarshipIngestionService scholarshipIngestionService;
    private final PlacementIngestionService placementIngestionService;


    @PostMapping("/faculty/single")
    public ResponseEntity<String> ingestSingleFaculty(@RequestParam String url) {
        try {
            facultyIngestionService.ingest(url);
            return ResponseEntity.ok("Faculty ingested successfully: " + url);
        } catch (Exception e) {
            log.error("Faculty ingestion failed for URL '{}': {}", url, e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body("Faculty ingestion FAILED for: " + url + "\nReason: " + e.getMessage());
        }
    }

    @PostMapping("/faculty/category")
    public ResponseEntity<String> ingestFacultyByCategory(@RequestParam FacultyCategory type) {
        try {
            facultyIngestionService.ingestCategory(type);
            return ResponseEntity.ok("Category ingestion complete: " + type);
        } catch (Exception e) {
            log.error("Faculty category ingestion failed for '{}': {}", type, e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body("Faculty category ingestion FAILED for: " + type + "\nReason: " + e.getMessage());
        }
    }


    @PostMapping("/notice")
    public ResponseEntity<String> ingestNotice() {
        try {
            noticeIngestionService.ingestAll();
            return ResponseEntity.ok("Notice ingestion complete");
        } catch (Exception e) {
            log.error("Notice ingestion failed: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body("Notice ingestion FAILED\nReason: " + e.getMessage());
        }
    }


    @PostMapping("/scholarship")
    public ResponseEntity<String> ingestScholarship(@RequestBody ScholarshipIngestionRequest request) {
        try {
            scholarshipIngestionService.ingest(request);
            return ResponseEntity.ok("Scholarship ingested successfully: " + request.getTitle());
        } catch (Exception e) {
            log.error("Scholarship ingestion failed for '{}': {}", request.getTitle(), e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body("Scholarship ingestion FAILED for: " + request.getTitle() + "\nReason: " + e.getMessage());
        }
    }

    
    @PostMapping("/scholarship/bulk")
    public ResponseEntity<String> ingestScholarshipBulk(@RequestBody List<ScholarshipIngestionRequest> requests) {
        try {
            scholarshipIngestionService.ingestAll(requests);
            return ResponseEntity.ok("Bulk scholarship ingestion complete: " + requests.size() + " PDF(s) processed");
        } catch (Exception e) {
            log.error("Bulk scholarship ingestion failed: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body("Bulk scholarship ingestion FAILED\nReason: " + e.getMessage());
        }
    }


    // ── Placement ─────────────────────────────────────────────────────────────

    @PostMapping("/placement")
    public ResponseEntity<String> ingestPlacement(@RequestBody PlacementIngestionRequest request) {
        try {
            placementIngestionService.ingest(request);
            return ResponseEntity.ok("Placement record ingested successfully: " + request.getTitle());
        } catch (Exception e) {
            log.error("Placement ingestion failed for '{}': {}", request.getTitle(), e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body("Placement ingestion FAILED for: " + request.getTitle() + "\nReason: " + e.getMessage());
        }
    }

    @PostMapping("/placement/bulk")
    public ResponseEntity<String> ingestPlacementBulk(@RequestBody List<PlacementIngestionRequest> requests) {
        try {
            placementIngestionService.ingestAll(requests);
            return ResponseEntity.ok("Bulk placement ingestion complete: " + requests.size() + " record(s) processed");
        } catch (Exception e) {
            log.error("Bulk placement ingestion failed: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body("Bulk placement ingestion FAILED\nReason: " + e.getMessage());
        }
    }
}
