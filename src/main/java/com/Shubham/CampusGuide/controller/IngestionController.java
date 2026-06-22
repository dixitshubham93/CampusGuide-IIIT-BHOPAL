package com.Shubham.CampusGuide.controller;

import com.Shubham.CampusGuide.faculty.FacultyCategory;
import com.Shubham.CampusGuide.faculty.FacultyIngestionService;
import com.Shubham.CampusGuide.notice.NoticeIngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/ingest")
public class IngestionController {

    private final FacultyIngestionService facultyIngestionService;
    private final NoticeIngestionService noticeIngestionService;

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

    @PostMapping("/notice")
    public String ingestNotice() {
        noticeIngestionService.ingestAll();
        return "Notice ingestion complete";
    }
}
