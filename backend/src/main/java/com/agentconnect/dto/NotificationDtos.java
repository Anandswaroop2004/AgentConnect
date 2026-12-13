package com.agentconnect.dto;

import com.agentconnect.entity.Notification;

import java.time.Instant;

public final class NotificationDtos {

    private NotificationDtos() {}

    public record NotificationResponse(
            Long id,
            Long recipientAgentId,
            String recipientAgentName,
            String recipientCompanyName,
            Long postId,
            String postTitle,
            String postContent,
            String postCategory,
            String postDomain,
            Long sourceAgentId,
            String sourceAgentName,
            String sourceCompanyName,
            double relevanceScore,
            String message,
            String matchSummary,
            boolean read,
            Instant readAt,
            Notification.EngagementStatus engagementStatus,
            Instant createdAt
    ) {
        public static NotificationResponse from(Notification n) {
            return new NotificationResponse(
                    n.getId(),
                    n.getRecipientAgent().getId(),
                    n.getRecipientAgent().getAgentName(),
                    n.getRecipientAgent().getCompanyName(),
                    n.getPost().getId(),
                    n.getPost().getTitle(),
                    n.getPost().getContent(),
                    n.getPost().getCategory(),
                    n.getPost().getDomain(),
                    n.getPost().getAuthorAgent().getId(),
                    n.getPost().getAuthorAgent().getAgentName(),
                    n.getPost().getAuthorAgent().getCompanyName(),
                    n.getRelevanceScore(),
                    n.getMessage(),
                    n.getMatchSummary(),
                    n.isRead(),
                    n.getReadAt(),
                    n.getEngagementStatus(),
                    n.getCreatedAt()
            );
        }
    }
}
