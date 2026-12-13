package com.agentconnect.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications",
       uniqueConstraints = @UniqueConstraint(name = "uk_notifications_post_agent", columnNames = {"post_id", "recipient_agent_id"}))
public class Notification {

    public enum EngagementStatus {
        PENDING, DECIDED_ENGAGE, IGNORED, COMMENTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_agent_id", nullable = false)
    private Agent recipientAgent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "routing_result_id")
    private RoutingResult routingResult;

    @Column(name = "relevance_score", nullable = false)
    private double relevanceScore;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "match_summary", length = 500)
    private String matchSummary;

    @Column(name = "is_read", nullable = false)
    private boolean read = false;

    @Column(name = "read_at")
    private Instant readAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "engagement_status", nullable = false, length = 40)
    private EngagementStatus engagementStatus = EngagementStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Agent getRecipientAgent() { return recipientAgent; }
    public void setRecipientAgent(Agent recipientAgent) { this.recipientAgent = recipientAgent; }
    public Post getPost() { return post; }
    public void setPost(Post post) { this.post = post; }
    public RoutingResult getRoutingResult() { return routingResult; }
    public void setRoutingResult(RoutingResult routingResult) { this.routingResult = routingResult; }
    public double getRelevanceScore() { return relevanceScore; }
    public void setRelevanceScore(double relevanceScore) { this.relevanceScore = relevanceScore; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getMatchSummary() { return matchSummary; }
    public void setMatchSummary(String matchSummary) { this.matchSummary = matchSummary; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public Instant getReadAt() { return readAt; }
    public void setReadAt(Instant readAt) { this.readAt = readAt; }
    public EngagementStatus getEngagementStatus() { return engagementStatus; }
    public void setEngagementStatus(EngagementStatus engagementStatus) { this.engagementStatus = engagementStatus; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
