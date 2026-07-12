package com.Shubham.CampusGuide.scholarship;

import com.Shubham.CampusGuide.model.Resource;
import com.Shubham.CampusGuide.model.Scholarship;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Converts a list of {@link Scholarship} resources into plain text strings
 * suitable for embedding and storage in the vector store.
 *
 * <p>The text format is:
 * <pre>
 * Title: &lt;scholarship name&gt;
 * Source: &lt;pdf url&gt;
 * Published: &lt;date&gt;
 *
 * &lt;full extracted pdf text&gt;
 * </pre>
 */
@Component
@Slf4j
public class ScholarshipTransformer {

    public List<String> transform(List<Resource> resources) {
        log.info("Transforming {} scholarship resource(s) to text", resources.size());
        return resources.stream()
                .map(r -> toText((Scholarship) r))
                .toList();
    }

    private String toText(Scholarship s) {
        return """
                Title: %s
                Source: %s
                Published: %s

                Content:
                %s
                """.formatted(
                safe(s.getTitle()),
                safe(s.getUrl()),
                safe(s.getPublishedDate()),
                safe(s.getContent())
        );
    }

    private String safe(String val) {
        return val == null ? "" : val.trim();
    }
}
