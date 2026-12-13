package com.agentconnect.ai;

import com.agentconnect.dto.AnalyticsDtos;
import org.springframework.stereotype.Service;

@Service
public class LlmRouterService {

    private final OpenAiCompatibleLlmProvider openAiProvider;
    private final MockLlmProvider mockLlmProvider;
    private final EmbeddingProvider embeddingProvider;

    public LlmRouterService(OpenAiCompatibleLlmProvider openAiProvider,
                            MockLlmProvider mockLlmProvider,
                            EmbeddingProvider embeddingProvider) {
        this.openAiProvider = openAiProvider;
        this.mockLlmProvider = mockLlmProvider;
        this.embeddingProvider = embeddingProvider;
    }

    public LlmProvider getActiveLlmProvider() {
        return openAiProvider.isConfigured() ? openAiProvider : mockLlmProvider;
    }

    public LlmProvider.LlmGenerationResult generateComment(LlmProvider.CommentGenerationContext context) {
        LlmProvider provider = getActiveLlmProvider();
        return provider.generateComment(context);
    }

    public AnalyticsDtos.AiStatusResponse getAiStatus() {
        boolean genuine = openAiProvider.isConfigured();
        LlmProvider active = getActiveLlmProvider();
        boolean semantic = embeddingProvider.isAvailable();
        String notice = genuine
                ? "Live LLM provider active (" + active.getProviderName() + " / " + active.getModelName() + ")."
                : "Demo/Mock AI mode active because LLM_API_KEY is not configured. Generated comments are explicitly labeled MOCK_DEMO.";

        return new AnalyticsDtos.AiStatusResponse(
                openAiProvider.getProviderName(),
                genuine ? "LIVE_LLM" : "MOCK_DEMO",
                genuine,
                active.getModelName(),
                semantic,
                embeddingProvider.getModelName(),
                notice
        );
    }
}
