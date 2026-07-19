package com.Shubham.CampusGuide.config;

import org.mockito.Mockito;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Test-only beans that replace real external AI services.
 *
 * <p>This configuration is imported by {@code CampusGuideApplicationTests} via
 * {@code @Import(TestBeanConfiguration.class)}. It satisfies all injection points
 * that normally require a live AI provider, without making any HTTP calls.
 *
 * <p>Why this approach instead of {@code @MockBean}?
 * {@code @MockBean} fields in the test class are processed after the
 * {@code ApplicationContext} is refreshed, but {@code VectorStoreConfiguration}
 * and {@code SemanticCacheService} call {@code embeddingModel.embed(...)} inside
 * {@code ApplicationRunner} beans — which run during context startup. A Mockito
 * mock returns {@code null} by default for array-return methods, causing a
 * {@code NullPointerException} before the test method even runs.
 *
 * <p>A {@code @TestConfiguration} bean is registered as a full Spring
 * {@code @Bean}, so it is available and pre-configured before any runner executes.
 */
@TestConfiguration
public class TestBeanConfiguration {

    /**
     * Stub {@link EmbeddingModel} that returns a fixed 768-dimension zero vector.
     *
     * <p>This satisfies the "dimension probe" call made by both
     * {@code VectorStoreConfiguration.ensureCollectionsExist} and
     * {@code SemanticCacheService.ensureSemanticCacheIndex} at startup — no
     * Gemini API key or network access required.
     *
     * <p>{@code @Primary} ensures this bean wins over any residual auto-configured
     * embedding beans that may slip through the exclusion list.
     */
    @Bean
    @Primary
    public EmbeddingModel embeddingModel() {
        EmbeddingModel stub = Mockito.mock(EmbeddingModel.class);
        // Return a 768-dim zero vector — matches text-embedding-004 output dimension
        Mockito.when(stub.embed(Mockito.anyString())).thenReturn(new float[768]);
        return stub;
    }
}
