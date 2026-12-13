package com.agentconnect.ai;

import com.agentconnect.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class ConfigurableEmbeddingProvider implements EmbeddingProvider {

    private static final Logger log = LoggerFactory.getLogger(ConfigurableEmbeddingProvider.class);

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    public ConfigurableEmbeddingProvider(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean isAvailable() {
        AppProperties.Ai.Embedding emb = appProperties.getAi().getEmbedding();
        String key = (emb.getApiKey() != null && !emb.getApiKey().isBlank())
                ? emb.getApiKey()
                : appProperties.getAi().getApiKey();
        return emb.isEnabled() && key != null && !key.isBlank();
    }

    @Override
    public String getProviderName() {
        return isAvailable() ? "openai-compatible-embeddings" : "disabled";
    }

    @Override
    public String getModelName() {
        return isAvailable() ? appProperties.getAi().getEmbedding().getModel() : "none";
    }

    @Override
    public double cosineSimilarity(String textA, String textB) {
        if (!isAvailable()) {
            return 0.0;
        }
        try {
            double[] vecA = fetchEmbedding(textA);
            double[] vecB = fetchEmbedding(textB);
            return computeCosine(vecA, vecB);
        } catch (Exception ex) {
            log.warn("Embedding similarity call failed, falling back to 0.0 semantic score: {}", ex.getMessage());
            return 0.0;
        }
    }

    private double[] fetchEmbedding(String text) throws Exception {
        AppProperties.Ai.Embedding emb = appProperties.getAi().getEmbedding();
        String key = (emb.getApiKey() != null && !emb.getApiKey().isBlank())
                ? emb.getApiKey()
                : appProperties.getAi().getApiKey();

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(appProperties.getAi().getTimeoutMs());
        factory.setReadTimeout(appProperties.getAi().getTimeoutMs());

        RestClient client = RestClient.builder()
                .baseUrl(emb.getBaseUrl())
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + key.trim())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();

        String raw = client.post()
                .uri("/embeddings")
                .body(Map.of("model", emb.getModel(), "input", text))
                .retrieve()
                .body(String.class);

        JsonNode arr = objectMapper.readTree(raw).path("data").path(0).path("embedding");
        double[] vector = new double[arr.size()];
        for (int i = 0; i < arr.size(); i++) {
            vector[i] = arr.get(i).asDouble();
        }
        return vector;
    }

    private double computeCosine(double[] a, double[] b) {
        if (a.length == 0 || a.length != b.length) {
            return 0.0;
        }
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        return Math.max(0.0, dot / (Math.sqrt(normA) * Math.sqrt(normB)));
    }
}
