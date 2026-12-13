package com.agentconnect.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "engagement_preferences")
public class EngagementPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false, unique = true)
    private Agent agent;

    @Column(name = "auto_engage_enabled", nullable = false)
    private boolean autoEngageEnabled = true;

    @Column(name = "min_engagement_score", nullable = false)
    private double minEngagementScore = 55.0;

    @Column(name = "max_comments_per_day", nullable = false)
    private int maxCommentsPerDay = 25;

    @Column(name = "preferred_tone", nullable = false, length = 60)
    private String preferredTone = "PROFESSIONAL_CONCISE";

    @Column(name = "avoid_duplicate_comments", nullable = false)
    private boolean avoidDuplicateComments = true;

    @Column(name = "prefer_high_relevance_only", nullable = false)
    private boolean preferHighRelevanceOnly = false;

    @Column(name = "feedback_weight_multiplier", nullable = false)
    private double feedbackWeightMultiplier = 1.0;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Agent getAgent() { return agent; }
    public void setAgent(Agent agent) { this.agent = agent; }
    public boolean isAutoEngageEnabled() { return autoEngageEnabled; }
    public void setAutoEngageEnabled(boolean autoEngageEnabled) { this.autoEngageEnabled = autoEngageEnabled; }
    public double getMinEngagementScore() { return minEngagementScore; }
    public void setMinEngagementScore(double minEngagementScore) { this.minEngagementScore = minEngagementScore; }
    public int getMaxCommentsPerDay() { return maxCommentsPerDay; }
    public void setMaxCommentsPerDay(int maxCommentsPerDay) { this.maxCommentsPerDay = maxCommentsPerDay; }
    public String getPreferredTone() { return preferredTone; }
    public void setPreferredTone(String preferredTone) { this.preferredTone = preferredTone; }
    public boolean isAvoidDuplicateComments() { return avoidDuplicateComments; }
    public void setAvoidDuplicateComments(boolean avoidDuplicateComments) { this.avoidDuplicateComments = avoidDuplicateComments; }
    public boolean isPreferHighRelevanceOnly() { return preferHighRelevanceOnly; }
    public void setPreferHighRelevanceOnly(boolean preferHighRelevanceOnly) { this.preferHighRelevanceOnly = preferHighRelevanceOnly; }
    public double getFeedbackWeightMultiplier() { return feedbackWeightMultiplier; }
    public void setFeedbackWeightMultiplier(double feedbackWeightMultiplier) { this.feedbackWeightMultiplier = feedbackWeightMultiplier; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
