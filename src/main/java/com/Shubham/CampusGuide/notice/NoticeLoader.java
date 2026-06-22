package com.Shubham.CampusGuide.notice;

import com.Shubham.CampusGuide.model.Notice;
import com.Shubham.CampusGuide.model.Resource;
import com.Shubham.CampusGuide.model.ResourceType;
import com.Shubham.CampusGuide.notice.dto.NoticeApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class NoticeLoader {

    private final RestTemplate restTemplate;

    public List<Resource> load(String apiUrl) {
        log.info("Calling notice API: {}", apiUrl);
        NoticeApiResponse[] responses = restTemplate.getForObject(apiUrl, NoticeApiResponse[].class);

        if (responses == null || responses.length == 0) {
            log.warn("Empty response from notice API");
            return List.of();
        }

        List<Resource> notices = new ArrayList<>();
        for (NoticeApiResponse resp : responses) {
            try {
                notices.add(buildNotice(resp));
            } catch (Exception e) {
                log.error("Failed to process notice {}: {}", resp.getNoticeId(), e.getMessage());
            }
        }

        log.info("Loaded {} notices from API", notices.size());
        return notices;
    }

    private Notice buildNotice(NoticeApiResponse resp) {
        String documents = parseDocuments(resp.getNoticeData(), resp.getFileData());
        String date = resp.getPublishedDate() != null && resp.getPublishedDate().length() >= 10
                ? resp.getPublishedDate().substring(0, 10)
                : "";

        return Notice.builder()
                .id(UUID.nameUUIDFromBytes(resp.getNoticeId().getBytes()).toString())
                .noticeId(resp.getNoticeId())
                .title(resp.getTitle() != null ? resp.getTitle().trim() : "")
                .publishedDate(date)
                .fileData(resp.getFileData())
                .documents(documents)
                .type(ResourceType.NOTICE)
                .build();
    }

    private String parseDocuments(String noticeData, String baseUrl) {
        if (noticeData == null || noticeData.isBlank()) return "";

        StringBuilder sb = new StringBuilder();
        String[] entries = noticeData.split("\\$");

        for (String entry : entries) {
            String[] fields = entry.split(";");
            if (fields.length < 3) continue;

            String docTitle = fields[0].trim();
            String fileNumber = fields[2].trim();
            String fileType = fields.length > 3 ? fields[3].trim() : "PDF";
            String extension = fileType.equalsIgnoreCase("Docs") ? ".docx" : ".pdf";
            String docUrl = baseUrl + "/" + fileNumber + extension;

            sb.append("- ").append(docTitle).append(" → ").append(docUrl).append("\n");
        }

        return sb.toString().trim();
    }
}
