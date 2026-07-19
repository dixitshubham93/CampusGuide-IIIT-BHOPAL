package com.Shubham.CampusGuide;

import com.Shubham.CampusGuide.config.TestBeanConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Context-load smoke test — verifies that Spring can wire all beans without errors.
 *
 * Uses the "groq" profile so GroqConfiguration creates the ChatModel,
 * and the "test" profile which:
 *   - Supplies fake API key placeholders so property resolution doesn't fail.
 *   - Excludes the real Gemini Embedding auto-configuration.
 *   - Lets TestBeanConfiguration provide a stub EmbeddingModel that returns
 *     a fixed vector without making any HTTP calls.
 *
 * Infra services (PostgreSQL, Redis, Qdrant) connect to Docker-local defaults
 * and require no API keys, so docker compose up is the only prerequisite.
 */
@SpringBootTest
@ActiveProfiles({"groq", "test"})
@Import(TestBeanConfiguration.class)
class CampusGuideApplicationTests {

    @Test
    void contextLoads() {
    }

}
