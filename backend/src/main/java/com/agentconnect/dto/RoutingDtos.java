package com.agentconnect.dto;

import com.agentconnect.entity.RoutingResult;

import java.time.Instant;
import java.util.List;

public final class RoutingDtos {

    private RoutingDtos() {}

    public record RoutingResultResponse(
            Long id,
            Long postId,
            String postTitle,
            Long agentId,
            String agentName,
            String companyName,
            double relevanceScore,
            double categoryScore,
            double keywordScore,
            double topicScore,
            double domainScore,
            double semanticScore,
            double feedbackAdjustment,
            boolean semanticActive,
            double effectiveThreshold,
            List<String> matchedCategories,
            List<String> matchedTopics,
            List<String> matchedKeywords,
            RoutingResult.RoutingDecision routingDecision,
            String matchExplanation,
            Instant routedAt
    ) {
        public static RoutingResultResponse from(RoutingResult rr) {
            return new RoutingResultResponse(
                    rr.getId(),
                    rr.getPost().getId(),
                    rr.getPost().getTitle(),
                    rr.getAgent().getId(),
                    rr.getAgent().getAgentName(),
                    rr.getAgent().getCompanyName(),
                    rr.getRelevanceScore(),
                    rr.getCategoryScore(),
                    rr.getKeywordScore(),
                    rr.getTopicScore(),
                    rr.getDomainScore(),
                    rr.getSemanticScore(),
                    rr.getFeedbackAdjustment(),
                    rr.isSemanticActive(),
                    rr.getEffectiveThreshold(),
                    rr.getMatchedCategories(),
                    rr.getMatchedTopics(),
                    rr.getMatchedKeywords(),
                    rr.getRoutingDecision(),
                    rr.getMatchExplanation(),
                    rr.getRoutedAt()
            );
        }
    }
}
