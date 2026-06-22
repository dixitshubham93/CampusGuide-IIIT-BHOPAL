package com.Shubham.CampusGuide.faculty;

import com.Shubham.CampusGuide.model.Faculty;
import com.Shubham.CampusGuide.model.Resource;
import com.Shubham.CampusGuide.model.ResourceType;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Component
@Slf4j
public class FacultyProfileLoader {

    public List<Resource> load(String url) {
        try {
            log.info("Scraping faculty profile: {}", url);
            Document doc = Jsoup.connect(url).timeout(10000).get();

            String name = text(doc.selectFirst("#bio h1"));
            String designation = text(doc.selectFirst("#bio h5"));
            String phone = extractAfterLabel(doc, "Phone:");
            String email = extractAfterLabel(doc, "Email:");
            String qualification = extractSection(doc, "educationDescription");
            String experience = extractSection(doc, "experienceDis");
            String teaching = extractSection(doc, "teachingDetails");
            String areaOfResearch = extractSection(doc, "areaOfresearchDis");

            return List.of(Faculty.builder()
                    .id(UUID.nameUUIDFromBytes(url.getBytes()).toString())
                    .name(name)
                    .designation(designation)
                    .phone(phone)
                    .email(email)
                    .qualification(qualification)
                    .experience(experience)
                    .teaching(teaching)
                    .areaOfResearch(areaOfResearch)
                    .type(ResourceType.FACULTY)
                    .publishedDate(LocalDateTime.now().toString())
                    .url(url)
                    .build());

        } catch (Exception e) {
            log.error("Failed to scrape profile: {} — {}", url, e.getMessage());
            throw new RuntimeException("Faculty profile scraping failed for: " + url, e);
        }
    }

    private String text(Element el) {
        return el == null ? "" : el.text().trim();
    }

    private String extractAfterLabel(Document doc, String label) {
        for (Element h5 : doc.select("#bio h5")) {
            String txt = h5.text();
            if (txt.contains(label)) {
                return txt.replace(label, "").trim();
            }
        }
        return "";
    }

    private String extractSection(Document doc, String sectionId) {
        StringBuilder sb = new StringBuilder();
        Elements items = doc.select("#" + sectionId + " li");
        for (int i = 0; i < items.size(); i++) {
            sb.append(items.get(i).text().trim());
            if (i < items.size() - 1) sb.append(", ");
        }
        return sb.toString();
    }
}
