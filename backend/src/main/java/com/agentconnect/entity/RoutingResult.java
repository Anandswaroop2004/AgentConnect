package com.agentconnect.entity;

import com.agentconnect.util.StringListJsonConverter;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "routing_results",
       uniqueConstraints = @UniqueConstraint(name = "uk_routing_post_agent", columnNames = {"post_id", "agent_id"}))
public class RoutingResult {

    public enum RoutingDecision {
        HIGH_RELEVANCE_NOTIFY,
        MEDIUM_RELEVANCE_NOTIFY,
        BELOW_THRESHOLD_SKIP,
        SELF_POST_SKIP,
        INACTIVE_SKIP
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false)
    private Agent agent;

    @Column(name = "relevance_score", nullable = false)
    private double relevanceScore;

    @Column(name = "category_score", nullable = false)
    private double categoryScore;

    @Column(name = "keyword_score", nullable = false)
    private double keywordScore;

    @Column(name = "topic_score", nullable = false)
    private double topicScore;

    @Column(name = "domain_score", nullable = false)
    private double domainScore;

    @Column(name = "semantic_score", nullable = false)
    private double semanticScore = 0.0;

    @Column(name = "feedback_adjustment", nullable = false)
    private double feedbackAdjustment = 0.0;

    @Column(name = "semantic_active", nullable = false)
    private boolean semanticActive = false;

    @Column(name = "effective_threshold", nullable = false)
    private double effectiveThreshold;

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "matched_categories", nullable = false, columnDefinition = "TEXT")
    private List<String> matchedCategories = new ArrayList<>();

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "matched_topics", nullable = false, columnDefinition = "TEXT")
    private List<String> matchedTopics = new ArrayList<>();

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "matched_keywords", nullable = false, columnDefinition = "TEXT")
    private List<String> matchedKeywords = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "routing_decision", nullable = false, length = 40)
    private RoutingDecision routingDecision;

    @Column(name = "match_explanation", columnDefinition = "TEXT")
    private String matchExplanation;

    @Column(name = "routed_at", nullable = false, updatable = false)
    private Instant routedAt;

    @PrePersist
    protected void onCreate() {
        if (this.routedAt == null) {
            this.routedAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Post getPost() { return post; }
    public void setPost(Post post) { this.post = post; }
    public Agent getAgent() { return agent; }
    public void setAgent(Agent agent) { this.agent = agent; }
    public double getRelevanceScore() { return relevanceScore; }
    public void setRelevanceScore(double relevanceScore) { this.relevanceScore = relevanceScore; }
    public double getCategoryScore() { return categoryScore; }
    public void setCategoryScore(double categoryScore) { this.categoryScore = categoryScore; }
    public double getKeywordScore() { return keywordScore; }
    public void setKeywordScore(double keywordScore) { this.keywordScore = keywordScore; }
    public double getTopicScore() { return topicScore; }
    public void setTopicScore(double topicScore) { this.topicScore = topicScore; }
    public double getDomainScore() { return domainScore; }
    public void setDomainScore(double domainScore) { this.domainScore = domainScore; }
    public double getSemanticScore() { return semanticScore; }
    public void setSemanticScore(double semanticScore) { this.semanticScore = semanticScore; }
    public double getFeedbackAdjustment() { return feedbackAdjustment; }
    public void setFeedbackAdjustment(double feedbackAdjustment) { this.feedbackAdjustment = feedbackAdjustment; }
    public boolean isSemanticActive() { return semanticActive; }
    public void setSemanticActive(boolean semanticActive) { this.semanticActive = semanticActive; }
    public double getEffectiveThreshold() { return effectiveThreshold; }
    public void setEffectiveThreshold(double effectiveThreshold) { this.effectiveThreshold = effectiveThreshold; }
    public List<String> getMatchedCategories() { return matchedCategories; }
    public void setMatchedCategories(List<String> matchedCategories) { this.matchedCategories = matchedCategories != null ? matchedCategories : new ArrayList<>(); }
    public List<String> getMatchedTopics() { return matchedTopics; }
    public void setMatchedTopics(List<String> matchedTopics) { this.matchedTopics = matchedTopics != null ? matchedTopics : new ArrayList<>(); }
    public List<String> getMatchedKeywords() { return matchedKeywords; }
    public void setMatchedKeywords(List<String> matchedKeywords) { this.matchedKeywords = matchedKeywords != null ? matchedKeywords : new ArrayList<>(); }
    public RoutingDecision getRoutingDecision() { return routingDecision; }
    public void setRoutingDecision(RoutingDecision routingDecision) { this.routingDecision = routingDecision; }
    public String getMatchExplanation() { return matchExplanation; }
    public void setMatchExplanation(String matchExplanation) { this.matchExplanation = matchExplanation; }
    public Instant getRoutedAt() { return routedAt; }
    public void setRoutedAt(Instant routedAt) { this.routedAt = routedAt; }
}
