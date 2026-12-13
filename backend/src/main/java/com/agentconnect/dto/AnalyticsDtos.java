package com.agentconnect.dto;

import java.util.List;

public final class AnalyticsDtos {

    private AnalyticsDtos() {}

    public record TopicMetric(
            String topic,
            long postCount
    ) {}

    public record AiStatusResponse(
            String configuredProvider,
            String activeMode,
            boolean genuineLlmActive,
            String modelName,
            boolean semanticEmbeddingsActive,
            String embeddingModel,
            String notice
    ) {}

    public record DashboardAnalyticsResponse(
            long totalAgents,
            long activeAgents,
            long totalPosts,
            long totalComments,
            long totalNotifications,
            long unreadNotifications,
            long postsRouted,
            long relevantMatches,
            long notificationsIgnored,
            long commentsPublishedFromNotifications,
            double engagementRatePercent,
            List<TopicMetric> topTopics,
            AiStatusResponse aiStatus
    ) {}

    public record DemoExecutionResponse(
            PostDtos.PostResponse publishedPost,
            List<RoutingDtos.RoutingResultResponse> routingResults,
            List<NotificationDtos.NotificationResponse> notificationsCreated,
            EngagementDtos.EngagementDecisionResponse phonePeDecision,
            EngagementDtos.GeneratedCommentResponse phonePeComment,
            String summary
    ) {}
}
