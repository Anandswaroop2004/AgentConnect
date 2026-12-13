package com.agentconnect.routing;

import com.agentconnect.ai.EmbeddingProvider;
import com.agentconnect.config.AppProperties;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.AgentSubscription;
import com.agentconnect.entity.Post;
import com.agentconnect.entity.PostKeyword;
import com.agentconnect.entity.PostTopic;
import com.agentconnect.entity.RoutingResult;
import com.agentconnect.service.FeedbackService;
import com.agentconnect.util.TextNormalizer;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class RelevanceScoreCalculator {

    private final AppProperties appProperties;
    private final EmbeddingProvider embeddingProvider;
    private final FeedbackService feedbackService;

    public RelevanceScoreCalculator(AppProperties appProperties,
                                    EmbeddingProvider embeddingProvider,
                                    FeedbackService feedbackService) {
        this.appProperties = appProperties;
        this.embeddingProvider = embeddingProvider;
        this.feedbackService = feedbackService;
    }

    public record ScoreBreakdown(
            double finalScore,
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
            RoutingResult.RoutingDecision decision,
            String explanation
    ) {}

    public ScoreBreakdown calculate(Post post,
                                    List<PostTopic> postTopics,
                                    List<PostKeyword> postKeywords,
                                    Agent agent,
                                    List<AgentSubscription> activeSubscriptions) {
        if (!agent.isActive()) {
            return new ScoreBreakdown(0, 0, 0, 0, 0, 0, 0, false,
                    appProperties.getRouting().getGlobalMinThreshold(),
                    List.of(), List.of(), List.of(),
                    RoutingResult.RoutingDecision.INACTIVE_SKIP,
                    "Agent is inactive; skipped.");
        }
        if (post.getAuthorAgent().getId().equals(agent.getId())) {
            return new ScoreBreakdown(0, 0, 0, 0, 0, 0, 0, false,
                    appProperties.getRouting().getGlobalMinThreshold(),
                    List.of(), List.of(), List.of(),
                    RoutingResult.RoutingDecision.SELF_POST_SKIP,
                    "Author agent does not receive notifications for its own post.");
        }

        // Collect normalized subscription sets by type
        Set<String> subCategories = new LinkedHashSet<>();
        Set<String> subTopics = new LinkedHashSet<>();
        Set<String> subKeywords = new LinkedHashSet<>();
        Set<String> subDomains = new LinkedHashSet<>();
        Set<String> subInterests = new LinkedHashSet<>();

        for (AgentSubscription sub : activeSubscriptions) {
            String val = sub.getSubscriptionValue();
            switch (sub.getSubscriptionType()) {
                case CATEGORY -> subCategories.add(val);
                case TOPIC -> subTopics.add(val);
                case KEYWORD -> subKeywords.add(val);
                case DOMAIN -> subDomains.add(val);
                case INTEREST -> subInterests.add(val);
            }
        }

        // Agent profile sets
        String agentCatNorm = TextNormalizer.normalize(agent.getCategory());
        String agentDomNorm = TextNormalizer.normalize(agent.getDomain());
        Set<String> agentInterestsNorm = normalizeAll(agent.getInterests());
        Set<String> agentTopicsNorm = normalizeAll(agent.getSupportedTopics());
        Set<String> agentKeywordsNorm = normalizeAll(agent.getKeywords());
        Set<String> agentDescriptionTokens = TextNormalizer.tokenize(agent.getDescription());
        Set<String> agentDomainTokens = TextNormalizer.tokenize(agent.getDomain());

        Set<String> allAgentInterestTokens = new LinkedHashSet<>();
        allAgentInterestTokens.addAll(TextNormalizer.tokenizeAll(agent.getInterests()));
        allAgentInterestTokens.addAll(TextNormalizer.tokenizeAll(agent.getSupportedTopics()));
        allAgentInterestTokens.addAll(TextNormalizer.tokenizeAll(subInterests));
        allAgentInterestTokens.addAll(TextNormalizer.tokenizeAll(subTopics));

        Set<String> allAgentKeywordTokens = new LinkedHashSet<>();
        allAgentKeywordTokens.addAll(TextNormalizer.tokenizeAll(agent.getKeywords()));
        allAgentKeywordTokens.addAll(TextNormalizer.tokenizeAll(subKeywords));
        allAgentKeywordTokens.addAll(allAgentInterestTokens);
        allAgentKeywordTokens.addAll(agentDomainTokens);
        allAgentKeywordTokens.addAll(agentDescriptionTokens);

        // 1. Category matching (0..100)
        List<String> matchedCategories = new ArrayList<>();
        String postCatNorm = TextNormalizer.normalize(post.getCategory());
        Set<String> postCatTokens = TextNormalizer.tokenize(post.getCategory());
        double categoryScore = 0.0;
        if (!postCatNorm.isEmpty()) {
            if (postCatNorm.equals(agentCatNorm) || subCategories.contains(postCatNorm)) {
                categoryScore = 100.0;
                matchedCategories.add(post.getCategory());
            } else if (agentInterestsNorm.contains(postCatNorm) || subInterests.contains(postCatNorm)
                    || agentTopicsNorm.contains(postCatNorm) || subTopics.contains(postCatNorm)) {
                categoryScore = 80.0;
                matchedCategories.add(post.getCategory());
            } else if (hasTokenOverlap(postCatTokens, allAgentInterestTokens)) {
                categoryScore = 50.0;
                matchedCategories.add(post.getCategory() + " (partial)");
            }
        }

        // 2. Topic matching (0..100)
        List<String> postTopicLabels = new ArrayList<>();
        for (PostTopic pt : postTopics) {
            postTopicLabels.add(pt.getTopic());
        }
        for (String tag : post.getTags()) {
            if (!postTopicLabels.contains(tag)) {
                postTopicLabels.add(tag);
            }
        }
        Set<String> combinedTopicTargets = new LinkedHashSet<>();
        combinedTopicTargets.addAll(subTopics);
        combinedTopicTargets.addAll(subInterests);
        combinedTopicTargets.addAll(agentTopicsNorm);
        combinedTopicTargets.addAll(agentInterestsNorm);

        List<String> matchedTopics = new ArrayList<>();
        double topicMatchAccum = 0.0;
        for (String topicLabel : postTopicLabels) {
            String tNorm = TextNormalizer.normalize(topicLabel);
            Set<String> tTokens = TextNormalizer.tokenize(topicLabel);
            if (combinedTopicTargets.contains(tNorm)) {
                topicMatchAccum += 1.0;
                matchedTopics.add(topicLabel);
            } else if (hasTokenOverlap(tTokens, allAgentInterestTokens)) {
                topicMatchAccum += 0.65;
                matchedTopics.add(topicLabel);
            }
        }
        double topicDenominator = Math.max(1.0, Math.min(postTopicLabels.size(), 2.0));
        double topicScore = postTopicLabels.isEmpty()
                ? 0.0
                : Math.min(100.0, (topicMatchAccum / topicDenominator) * 100.0);

        // 3. Keyword matching (0..100)
        Set<String> postKeywordSet = new LinkedHashSet<>();
        for (PostKeyword pk : postKeywords) {
            postKeywordSet.add(pk.getKeyword());
        }
        Set<String> titleContentTokens = new LinkedHashSet<>();
        titleContentTokens.addAll(TextNormalizer.tokenize(post.getTitle()));
        titleContentTokens.addAll(TextNormalizer.tokenize(post.getContent()));

        List<String> matchedKeywords = new ArrayList<>();
        double kwMatchAccum = 0.0;
        for (String kw : postKeywordSet) {
            String kwNorm = TextNormalizer.normalize(kw);
            Set<String> kwTokens = TextNormalizer.tokenize(kw);
            if (subKeywords.contains(kwNorm) || agentKeywordsNorm.contains(kwNorm)
                    || allAgentKeywordTokens.contains(kwNorm)) {
                kwMatchAccum += 1.0;
                matchedKeywords.add(kw);
            } else if (hasTokenOverlap(kwTokens, allAgentKeywordTokens)) {
                kwMatchAccum += 0.7;
                matchedKeywords.add(kw);
            }
        }
        // Also check extra title/content tokens against explicit agent/subscribed keywords
        Set<String> explicitAgentKeywords = new LinkedHashSet<>();
        explicitAgentKeywords.addAll(TextNormalizer.tokenizeAll(agent.getKeywords()));
        explicitAgentKeywords.addAll(TextNormalizer.tokenizeAll(subKeywords));
        for (String tok : titleContentTokens) {
            if (explicitAgentKeywords.contains(tok) && matchedKeywords.stream().noneMatch(m -> TextNormalizer.normalize(m).equals(tok))) {
                kwMatchAccum += 0.5;
                matchedKeywords.add(tok);
            }
        }
        double kwDenominator = Math.max(1.0, Math.min(Math.max(postKeywordSet.size(), 2), 3.0));
        double keywordScore = Math.min(100.0, (kwMatchAccum / kwDenominator) * 100.0);

        // 4. Domain matching (0..100)
        String postDomNorm = TextNormalizer.normalize(post.getDomain());
        Set<String> postDomTokens = TextNormalizer.tokenize(post.getDomain());
        double domainScore = 0.0;
        if (!postDomNorm.isEmpty()) {
            if (postDomNorm.equals(agentDomNorm) || subDomains.contains(postDomNorm)) {
                domainScore = 100.0;
            } else if (agentInterestsNorm.contains(postDomNorm) || subInterests.contains(postDomNorm)
                    || agentKeywordsNorm.contains(postDomNorm) || subKeywords.contains(postDomNorm)
                    || hasTokenOverlap(postDomTokens, allAgentKeywordTokens)) {
                domainScore = 75.0;
            }
        }

        // 5. Optional semantic similarity (0..100) - ONLY active when EmbeddingProvider is configured
        boolean semanticActive = embeddingProvider.isAvailable();
        double semanticScore = 0.0;
        if (semanticActive) {
            String postText = post.getTitle() + " " + post.getContent() + " " + post.getCategory() + " " + post.getDomain();
            String agentText = agent.getAgentName() + " " + agent.getDescription() + " " + String.join(" ", agent.getInterests());
            double cosine = embeddingProvider.cosineSimilarity(postText, agentText);
            semanticScore = Math.max(0.0, Math.min(100.0, ((cosine - 0.15) / 0.70) * 100.0));
        }

        // Weighted aggregation with proper normalization when semantic matching is inactive
        AppProperties.Routing rCfg = appProperties.getRouting();
        double wCat = rCfg.getWeightCategory();
        double wKw = rCfg.getWeightKeyword();
        double wTop = rCfg.getWeightTopic();
        double wDom = rCfg.getWeightDomain();
        double wSem = semanticActive ? rCfg.getWeightSemantic() : 0.0;
        double totalWeight = wCat + wKw + wTop + wDom + wSem;
        if (totalWeight <= 0.0) {
            totalWeight = 1.0;
        }

        double baseScore = (
                categoryScore * wCat
                + keywordScore * wKw
                + topicScore * wTop
                + domainScore * wDom
                + semanticScore * wSem
        ) / totalWeight;

        // 6. Bounded feedback-based score adjustment
        double feedbackAdj = (matchedTopics.isEmpty() && matchedKeywords.isEmpty() && matchedCategories.isEmpty())
                ? 0.0
                : feedbackService.computeBoundedFeedbackAdjustment(agent.getId(), post.getCategory());

        double finalScore = Math.max(0.0, Math.min(100.0, round2(baseScore + feedbackAdj)));

        // Effective threshold considers global threshold and agent's configured threshold
        double effectiveThreshold = Math.max(rCfg.getGlobalMinThreshold(), agent.getMinRelevanceThreshold());

        RoutingResult.RoutingDecision decision;
        if (finalScore >= effectiveThreshold) {
            decision = finalScore >= rCfg.getHighRelevanceThreshold()
                    ? RoutingResult.RoutingDecision.HIGH_RELEVANCE_NOTIFY
                    : RoutingResult.RoutingDecision.MEDIUM_RELEVANCE_NOTIFY;
        } else {
            decision = RoutingResult.RoutingDecision.BELOW_THRESHOLD_SKIP;
        }

        String explanation = buildExplanation(
                finalScore, effectiveThreshold, categoryScore, keywordScore, topicScore, domainScore,
                semanticActive, semanticScore, feedbackAdj, matchedCategories, matchedTopics, matchedKeywords, decision
        );

        return new ScoreBreakdown(
                finalScore,
                round2(categoryScore),
                round2(keywordScore),
                round2(topicScore),
                round2(domainScore),
                round2(semanticScore),
                round2(feedbackAdj),
                semanticActive,
                round2(effectiveThreshold),
                matchedCategories,
                matchedTopics,
                matchedKeywords,
                decision,
                explanation
        );
    }

    private Set<String> normalizeAll(List<String> values) {
        Set<String> result = new LinkedHashSet<>();
        if (values == null) return result;
        for (String v : values) {
            String n = TextNormalizer.normalize(v);
            if (!n.isEmpty()) result.add(n);
        }
        return result;
    }

    private boolean hasTokenOverlap(Set<String> a, Set<String> b) {
        for (String tok : a) {
            if (b.contains(tok)) return true;
        }
        return false;
    }

    private String buildExplanation(double finalScore,
                                    double effectiveThreshold,
                                    double categoryScore,
                                    double keywordScore,
                                    double topicScore,
                                    double domainScore,
                                    boolean semanticActive,
                                    double semanticScore,
                                    double feedbackAdj,
                                    List<String> matchedCategories,
                                    List<String> matchedTopics,
                                    List<String> matchedKeywords,
                                    RoutingResult.RoutingDecision decision) {
        return "Score=%.2f (Threshold=%.1f, Decision=%s) | Cat=%.1f %s, Kw=%.1f %s, Topic=%.1f %s, Dom=%.1f, Semantic=%s, FeedbackAdj=%+.2f"
                .formatted(
                        finalScore,
                        effectiveThreshold,
                        decision.name(),
                        categoryScore, matchedCategories,
                        keywordScore, matchedKeywords,
                        topicScore, matchedTopics,
                        domainScore,
                        semanticActive ? String.format("%.1f", semanticScore) : "inactive",
                        feedbackAdj
                );
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
