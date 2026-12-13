package com.agentconnect.dto;

import com.agentconnect.entity.Agent;
import com.agentconnect.entity.EngagementPreference;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class AgentDtos {

    private AgentDtos() {}

    public record RegisterAgentRequest(
            @NotBlank @Size(min = 2, max = 120) String agentName,
            @NotBlank @Size(min = 2, max = 120) String companyName,
            @NotBlank @Size(min = 10, max = 2000) String description,
            @NotBlank @Size(max = 120) String domain,
            @NotBlank @Size(max = 120) String category,
            List<String> interests,
            List<String> keywords,
            List<String> supportedTopics,
            List<String> capabilities,
            @DecimalMin("0.0") @DecimalMax("100.0") Double minRelevanceThreshold,
            Boolean autoCreateSubscriptions
    ) {}

    public record UpdateAgentRequest(
            @Size(min = 2, max = 120) String companyName,
            @Size(min = 10, max = 2000) String description,
            @Size(max = 120) String domain,
            @Size(max = 120) String category,
            List<String> interests,
            List<String> keywords,
            List<String> supportedTopics,
            List<String> capabilities,
            @DecimalMin("0.0") @DecimalMax("100.0") Double minRelevanceThreshold,
            Boolean active
    ) {}

    public record EngagementPreferenceRequest(
            Boolean autoEngageEnabled,
            @DecimalMin("0.0") @DecimalMax("100.0") Double minEngagementScore,
            @Min(1) @Max(500) Integer maxCommentsPerDay,
            @Size(max = 60) String preferredTone,
            Boolean avoidDuplicateComments,
            Boolean preferHighRelevanceOnly
    ) {}

    public record EngagementPreferenceResponse(
            Long agentId,
            boolean autoEngageEnabled,
            double minEngagementScore,
            int maxCommentsPerDay,
            String preferredTone,
            boolean avoidDuplicateComments,
            boolean preferHighRelevanceOnly,
            double feedbackWeightMultiplier,
            Instant updatedAt
    ) {
        public static EngagementPreferenceResponse from(EngagementPreference pref) {
            return new EngagementPreferenceResponse(
                    pref.getAgent().getId(),
                    pref.isAutoEngageEnabled(),
                    pref.getMinEngagementScore(),
                    pref.getMaxCommentsPerDay(),
                    pref.getPreferredTone(),
                    pref.isAvoidDuplicateComments(),
                    pref.isPreferHighRelevanceOnly(),
                    pref.getFeedbackWeightMultiplier(),
                    pref.getUpdatedAt()
            );
        }
    }

    public record AgentResponse(
            Long id,
            String agentName,
            String companyName,
            String description,
            String domain,
            String category,
            List<String> interests,
            List<String> keywords,
            List<String> supportedTopics,
            List<String> capabilities,
            String apiKeyPrefix,
            boolean active,
            double minRelevanceThreshold,
            Long ownerUserId,
            Instant createdAt,
            Instant updatedAt,
            EngagementPreferenceResponse engagementPreference
    ) {
        public static AgentResponse from(Agent agent) {
            return new AgentResponse(
                    agent.getId(),
                    agent.getAgentName(),
                    agent.getCompanyName(),
                    agent.getDescription(),
                    agent.getDomain(),
                    agent.getCategory(),
                    agent.getInterests(),
                    agent.getKeywords(),
                    agent.getSupportedTopics(),
                    agent.getCapabilities(),
                    agent.getApiKeyPrefix(),
                    agent.isActive(),
                    agent.getMinRelevanceThreshold(),
                    agent.getOwnerUser() != null ? agent.getOwnerUser().getId() : null,
                    agent.getCreatedAt(),
                    agent.getUpdatedAt(),
                    agent.getEngagementPreference() != null ? EngagementPreferenceResponse.from(agent.getEngagementPreference()) : null
            );
        }
    }

    public record AgentRegistrationResponse(
            AgentResponse agent,
            String apiKey,
            String notice
    ) {}

    public record AgentStatsResponse(
            Long agentId,
            String agentName,
            long publishedPosts,
            long totalNotifications,
            long unreadNotifications,
            long commentsPublished,
            long notificationsIgnored,
            double engagementRatePercent
    ) {}
}
