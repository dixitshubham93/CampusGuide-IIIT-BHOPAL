package com.Shubham.CampusGuide.controller;

import com.Shubham.CampusGuide.faculty.FacultyCategory;
import com.Shubham.CampusGuide.faculty.FacultyIngestionService;
import com.Shubham.CampusGuide.notice.NoticeIngestionService;
import com.Shubham.CampusGuide.scholarship.ScholarshipIngestionService;
import com.Shubham.CampusGuide.scholarship.dto.ScholarshipIngestionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/ingest")
public class IngestionController {

    private final FacultyIngestionService facultyIngestionService;
    private final NoticeIngestionService noticeIngestionService;
    private final ScholarshipIngestionService scholarshipIngestionService;

    // ── Faculty ──────────────────────────────────────────────────────────────

    @PostMapping("/faculty/single")
    public String ingestSingleFaculty(@RequestParam String url) {
        facultyIngestionService.ingest(url);
        return "Faculty ingested: " + url;
    }

    @PostMapping("/faculty/category")
    public String ingestFacultyByCategory(@RequestParam FacultyCategory type) {
        facultyIngestionService.ingestCategory(type);
        return "Category ingestion complete: " + type;
    }

    // ── Notice ───────────────────────────────────────────────────────────────

    @PostMapping("/notice")
    public String ingestNotice() {
        noticeIngestionService.ingestAll();
        return "Notice ingestion complete";
    }

    // ── Scholarship (PDF) ─────────────────────────────────────────────────────

    /**
     * Ingest a single scholarship PDF.
     *
     * <p>Example request body:
     * <pre>
     * {
     *   "title": "National Scholarship Portal 2024-25",
     *   "pdfUrl": "https://iiitbhopal.ac.in/.../scholarship.pdf"
     * }
     * </pre>
     */
    @PostMapping("/scholarship")
    public String ingestScholarship(@RequestBody ScholarshipIngestionRequest request) {
        scholarshipIngestionService.ingest(request);
        return "Scholarship ingested: " + request.getTitle();
    }

    /**
     * Ingest multiple scholarship PDFs in one call.
     *
     * <p>Example request body:
     * <pre>
     * [
     *   { "title": "NSP 2024", "pdfUrl": "https://..." },
     *   { "title": "INSPIRE 2024", "pdfUrl": "https://..." }
     * ]
     * </pre>
     */
    @PostMapping("/scholarship/bulk")
    public String ingestScholarshipBulk(@RequestBody List<ScholarshipIngestionRequest> requests) {
        scholarshipIngestionService.ingestAll(requests);
        return "Bulk scholarship ingestion complete: " + requests.size() + " PDF(s) processed";
    }
}
