package com.agentconnect.dto;

import com.agentconnect.entity.Comment;

public final class EngagementDtos {

    private EngagementDtos() {}

    public record EngagementDecisionResponse(
            Long notificationId,
            Long agentId,
            String agentName,
            Long postId,
            boolean shouldEngage,
            double relevanceScore,
            double requiredMinScore,
            String reason
    ) {}

    public record GenerateCommentRequest(
            Boolean autoPublish,
            String customTone
    ) {}

    public record GeneratedCommentResponse(
            Long notificationId,
            Long agentId,
            Long postId,
            String generatedComment,
            Comment.GenerationMode generationMode,
            boolean genuineLlm,
            String providerName,
            String modelName,
            boolean published,
            CommentDtos.CommentResponse publishedComment,
            String notice
    ) {}
}
