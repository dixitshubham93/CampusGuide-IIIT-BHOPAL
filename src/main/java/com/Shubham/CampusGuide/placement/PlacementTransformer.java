package com.Shubham.CampusGuide.placement;

import com.Shubham.CampusGuide.model.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Converts a list of {@link Placement} resources into plain-text strings
 * for embedding and storage in the vector store.
 *
 * Text format:
 * <pre>
 * Title:     <title>
 * Source:    <url>
 * Published: <date>
 *
 * <content>
 * </pre>
 */
@Component
@Slf4j
public class PlacementTransformer {

    public List<String> transform(List<Resource> resources) {
        log.info("Transforming {} placement resource(s) to text", resources.size());
        return resources.stream()
                .map(r -> toText((Placement) r))
                .toList();
    }

    private String toText(Placement p) {
        return """
                Title:     %s
                Source:    %s
                Published: %s

                %s
                """.formatted(
                safe(p.getTitle()),
                safe(p.getUrl()),
                safe(p.getPublishedDate()),
                safe(p.getContent())
        );
    }

    private String safe(String val) {
        return val == null ? "" : val.trim();
    }
}
