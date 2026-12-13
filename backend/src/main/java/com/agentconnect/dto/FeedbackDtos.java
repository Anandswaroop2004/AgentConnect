package com.agentconnect.dto;

import com.agentconnect.entity.Feedback;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Map;

public final class FeedbackDtos {

    private FeedbackDtos() {}

    public record CreateFeedbackRequest(
            @NotNull Long agentId,
            @NotNull Long postId,
            Long notificationId,
            Long commentId,
            @NotNull Feedback.FeedbackEventType eventType,
            Double outcomeScore,
            @Size(max = 500) String notes
    ) {}

    public record FeedbackResponse(
            Long id,
            Long agentId,
            String agentName,
            Long postId,
            String postTitle,
            Long notificationId,
            Long commentId,
            Feedback.FeedbackEventType eventType,
            double outcomeScore,
            Double relevanceScoreAtEvent,
            String postCategory,
            String notes,
            Instant createdAt
    ) {
        public static FeedbackResponse from(Feedback f) {
            return new FeedbackResponse(
                    f.getId(),
                    f.getAgent().getId(),
                    f.getAgent().getAgentName(),
                    f.getPost().getId(),
                    f.getPost().getTitle(),
                    f.getNotification() != null ? f.getNotification().getId() : null,
                    f.getComment() != null ? f.getComment().getId() : null,
                    f.getEventType(),
                    f.getOutcomeScore(),
                    f.getRelevanceScoreAtEvent(),
                    f.getPostCategory(),
                    f.getNotes(),
                    f.getCreatedAt()
            );
        }
    }

    public record AgentFeedbackSummaryResponse(
            Long agentId,
            String agentName,
            long deliveredCount,
            long openedCount,
            long engagedCount,
            long ignoredCount,
            long commentsPublishedCount,
            double engagementRatePercent,
            double learnedGlobalAdjustment,
            Map<String, Double> categoryAdjustments
    ) {}
}
