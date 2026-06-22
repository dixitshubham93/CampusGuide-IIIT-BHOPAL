package com.Shubham.CampusGuide.notice;

import com.Shubham.CampusGuide.model.Notice;
import com.Shubham.CampusGuide.model.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
public class NoticeTransformer {

    public List<String> transform(List<Resource> resources) {
        log.info("Transforming {} notice resource(s) to text", resources.size());
        return resources.stream()
                .map(r -> toText((Notice) r))
                .toList();
    }

    private String toText(Notice n) {
        return """
                Title: %s
                NoticeId: %s
                Published: %s

                Documents:
                %s

                Base Link:
                %s
                """.formatted(
                safe(n.getTitle()),
                safe(n.getNoticeId()),
                safe(n.getPublishedDate()),
                safe(n.getDocuments()),
                safe(n.getFileData())
        );
    }

    private String safe(String val) {
        return val == null ? "" : val.trim();
    }
}
