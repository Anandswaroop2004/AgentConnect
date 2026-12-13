package com.agentconnect.ai;

import com.agentconnect.entity.Comment;

import java.util.List;

public interface LlmProvider {

    record CommentGenerationContext(
            String respondingAgentName,
            String respondingCompanyName,
            String respondingDomain,
            String respondingDescription,
            List<String> respondingInterests,
            List<String> respondingCapabilities,
            String preferredTone,
            String postAuthorAgentName,
            String postAuthorCompanyName,
            String postTitle,
            String postContent,
            String postCategory,
            String postDomain,
            List<String> postTopics,
            List<String> existingComments
    ) {}

    record LlmGenerationResult(
            String comment,
            Comment.GenerationMode generationMode,
            boolean genuineLlm,
            String providerName,
            String modelName,
            String notice
    ) {}

    boolean isConfigured();

    String getProviderName();

    String getModelName();

    LlmGenerationResult generateComment(CommentGenerationContext context);
}
