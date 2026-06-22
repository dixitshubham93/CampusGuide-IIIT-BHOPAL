package com.Shubham.CampusGuide.faculty;

import com.Shubham.CampusGuide.model.Faculty;
import com.Shubham.CampusGuide.model.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
public class FacultyTransformer {

    public List<String> transform(List<Resource> resources) {
        log.info("Transforming {} faculty resource(s) to text", resources.size());
        return resources.stream()
                .map(r -> toText((Faculty) r))
                .toList();
    }

    private String toText(Faculty f) {
        return """
                Name: %s
                Designation: %s
                Email: %s
                Phone: %s

                Qualification:
                %s

                Experience:
                %s

                Teaching:
                %s

                Research Areas:
                %s

                Profile Link:
                %s
                """.formatted(
                safe(f.getName()),
                safe(f.getDesignation()),
                safe(f.getEmail()),
                safe(f.getPhone()),
                safe(f.getQualification()),
                safe(f.getExperience()),
                safe(f.getTeaching()),
                safe(f.getAreaOfResearch()),
                safe(f.getUrl())
        );
    }

    private String safe(String val) {
        return val == null ? "" : val.trim();
    }
}
