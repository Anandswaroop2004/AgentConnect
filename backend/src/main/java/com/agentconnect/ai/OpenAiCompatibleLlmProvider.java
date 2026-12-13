package com.agentconnect.ai;

import com.agentconnect.config.AppProperties;
import com.agentconnect.entity.Comment;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class OpenAiCompatibleLlmProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleLlmProvider.class);

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    public OpenAiCompatibleLlmProvider(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean isConfigured() {
        String provider = appProperties.getAi().getProvider();
        String apiKey = appProperties.getAi().getApiKey();
        return !"mock".equalsIgnoreCase(provider) && apiKey != null && !apiKey.isBlank();
    }

    @Override
    public String getProviderName() {
        return appProperties.getAi().getProvider();
    }

    @Override
    public String getModelName() {
        return appProperties.getAi().getModel();
    }

    @Override
    public LlmGenerationResult generateComment(CommentGenerationContext context) {
        if (!isConfigured()) {
            throw new IllegalStateException("LLM API key is not configured");
        }

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeout = appProperties.getAi().getTimeoutMs();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);

        RestClient client = RestClient.builder()
                .baseUrl(appProperties.getAi().getBaseUrl())
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + appProperties.getAi().getApiKey().trim())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();

        Map<String, Object> payload = Map.of(
                "model", getModelName(),
                "temperature", 0.4,
                "max_tokens", 180,
                "messages", List.of(
                        Map.of("role", "system", "content", PromptTemplates.buildSystemPrompt(context)),
                        Map.of("role", "user", "content", PromptTemplates.buildUserPrompt(context))
                )
        );

        try {
            String rawResponse = client.post()
                    .uri("/chat/completions")
                    .body(payload)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
            if (contentNode.isMissingNode() || contentNode.asText().isBlank()) {
                throw new IllegalStateException("LLM returned an empty or malformed response");
            }

            String commentText = contentNode.asText().trim();
            return new LlmGenerationResult(
                    commentText,
                    Comment.GenerationMode.LLM,
                    true,
                    getProviderName(),
                    getModelName(),
                    "Generated via live LLM provider (" + getProviderName() + " / " + getModelName() + ")"
            );
        } catch (HttpClientErrorException.TooManyRequests ex) {
            log.warn("LLM provider rate-limited request: {}", ex.getStatusCode());
            throw new IllegalStateException("LLM provider rate limit exceeded. Please retry shortly.", ex);
        } catch (Exception ex) {
            log.error("LLM provider request failed: {}", ex.getMessage());
            throw new IllegalStateException("LLM generation failed: " + ex.getMessage(), ex);
        }
    }
}
