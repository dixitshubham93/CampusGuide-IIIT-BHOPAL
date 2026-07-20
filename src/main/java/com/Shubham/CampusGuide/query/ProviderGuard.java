package com.Shubham.CampusGuide.query;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Slf4j
@Component
public class ProviderGuard {

    private static final Map<String, String> MODEL_TO_PROVIDER = Map.ofEntries(
            Map.entry("gemini-2.0-flash",        "gemini"),
            Map.entry("gemini-2.0-pro",           "gemini"),
            Map.entry("gemini-1.5-pro",           "gemini"),
            Map.entry("gemini-1.5-flash",         "gemini"),
            Map.entry("gemini-1.5-flash-8b",      "gemini"),

            Map.entry("llama-3.3-70b-versatile",  "groq"),
            Map.entry("llama-3.1-8b-instant",     "groq"),
            Map.entry("mixtral-8x7b-32768",        "groq"),

            Map.entry("qwen2.5:7b-instruct",      "ollama"),
            Map.entry("llama3.2:3b",              "ollama"),
            Map.entry("llama3.1:8b",              "ollama"),
            Map.entry("mistral:7b",               "ollama"),
            Map.entry("phi4:14b",                 "ollama")
    );

   
    private static final Set<String> QUOTA_KEYWORDS = Set.of(
            "quota",
            "429",
            "resource_exhausted",
            "rate limit",
            "rate_limit",
            "too many requests",
            "exceeded"
    );

    private static final Map<String, String> PROVIDER_DISPLAY = Map.of(
            "gemini", "Gemini",
            "groq",   "Groq",
            "ollama", "Ollama"
    );

    private final String activeProfile;

    public ProviderGuard(@Value("${spring.profiles.active:gemini}") String activeProfile) {
        // The profile value may contain comma-separated profiles; take the first meaningful one.
        this.activeProfile = parseActiveProvider(activeProfile);
        log.info("[ProviderGuard] Active provider resolved as '{}'", this.activeProfile);
    }

   
    public String resolveProviderForModel(String model) {
        if (model == null || model.isBlank()) {
            return "unknown";
        }
        return MODEL_TO_PROVIDER.getOrDefault(model.trim().toLowerCase(), "unknown");
    }

    public String getActiveProvider() {
        return activeProfile;
    }

  
    public boolean isWrongProvider(String selectedModel) {
        String requested = resolveProviderForModel(selectedModel);
        return !"unknown".equals(requested) && !requested.equals(activeProfile);
    }

   
    public boolean isQuotaException(Exception e) {
        Throwable t = e;
        while (t != null) {
            String msg = t.getMessage();
            if (msg != null) {
                String lower = msg.toLowerCase();
                for (String keyword : QUOTA_KEYWORDS) {
                    if (lower.contains(keyword)) {
                        return true;
                    }
                }
            }
            t = t.getCause();
        }
        return false;
    }

    
    public String buildQuotaMessage(String requestedProvider) {
        String requested = PROVIDER_DISPLAY.getOrDefault(requestedProvider, capitalize(requestedProvider));
        String active    = PROVIDER_DISPLAY.getOrDefault(activeProfile,    capitalize(activeProfile));
        return String.format(
                "\u26a0\ufe0f %s quota has been reached. Please switch to %s to continue.",
                requested, active
        );
    }


    private static String parseActiveProvider(String rawProfile) {
        if (rawProfile == null || rawProfile.isBlank()) {
            return "gemini";
        }
        for (String token : rawProfile.split(",")) {
            String t = token.trim().toLowerCase();
            if (MODEL_TO_PROVIDER.containsValue(t)) {
                return t;
            }
        }
        return rawProfile.split(",")[0].trim().toLowerCase();
    }

    private static String capitalize(String s) {
        if (s == null || s.isBlank()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
