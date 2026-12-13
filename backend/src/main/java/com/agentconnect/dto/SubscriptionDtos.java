package com.agentconnect.dto;

import com.agentconnect.entity.AgentSubscription;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class SubscriptionDtos {

    private SubscriptionDtos() {}

    public record CreateSubscriptionRequest(
            @NotNull AgentSubscription.SubscriptionType subscriptionType,
            @NotBlank @Size(min = 1, max = 160) String value,
            @DecimalMin("0.0") @DecimalMax("100.0") Double minRelevanceThreshold,
            @DecimalMin("0.1") @DecimalMax("5.0") Double weight,
            Boolean enabled
    ) {}

    public record UpdateSubscriptionRequest(
            @Size(min = 1, max = 160) String value,
            @DecimalMin("0.0") @DecimalMax("100.0") Double minRelevanceThreshold,
            @DecimalMin("0.1") @DecimalMax("5.0") Double weight,
            Boolean enabled
    ) {}

    public record SubscriptionResponse(
            Long id,
            Long agentId,
            AgentSubscription.SubscriptionType subscriptionType,
            String normalizedValue,
            String displayValue,
            double minRelevanceThreshold,
            double weight,
            boolean enabled,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static SubscriptionResponse from(AgentSubscription sub) {
            return new SubscriptionResponse(
                    sub.getId(),
                    sub.getAgent().getId(),
                    sub.getSubscriptionType(),
                    sub.getSubscriptionValue(),
                    sub.getDisplayValue(),
                    sub.getMinRelevanceThreshold(),
                    sub.getWeight(),
                    sub.isEnabled(),
                    sub.getCreatedAt(),
                    sub.getUpdatedAt()
            );
        }
    }
}
