package com.Shubham.CampusGuide.faculty;

import com.Shubham.CampusGuide.faculty.dto.PageDataResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class FacultyDiscoveryLoader {

    private static final String API_URL =
            "https://iiitbhopal.ac.in/api/CMSData/GetPageData?Menu=M0003&SubMenu=SM0016&Nested=";
    private static final String IIIT_PROFILE_BASE = "https://iiitbhopal.ac.in/Document";

    private final RestTemplate restTemplate;

    public List<String> discoverProfileUrls(FacultyCategory category) {
        String url = API_URL + category.getNestedCode();
        log.info("Calling IIIT faculty API for category: {} → {}", category, url);

        PageDataResponse[] response = restTemplate.getForObject(url, PageDataResponse[].class);

        if (response == null || response.length == 0 || response[0].getRemark() == null) {
            log.warn("Empty or null response from IIIT API for category: {}", category);
            return List.of();
        }

        List<String> profileUrls = extractProfileUrls(response[0].getRemark());
        log.info("Discovered {} profile URLs for category: {}", profileUrls.size(), category);
        return profileUrls;
    }

    private List<String> extractProfileUrls(String html) {
        Document doc = Jsoup.parse(html);
        Elements links = doc.select("a[href]");

        return links.stream()
                .filter(a -> a.text().trim().equalsIgnoreCase("View More"))
                .map(a -> a.attr("href").trim())
                .filter(href -> href.startsWith(IIIT_PROFILE_BASE))
                .distinct()
                .collect(Collectors.toList());
    }
}
