package com.agentconnect.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "feedback")
public class Feedback {

    public enum FeedbackEventType {
        NOTIFICATION_DELIVERED,
        NOTIFICATION_OPENED,
        NOTIFICATION_IGNORED,
        ENGAGEMENT_DECIDED,
        COMMENT_GENERATED,
        COMMENT_PUBLISHED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false)
    private Agent agent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "notification_id")
    private Notification notification;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comment_id")
    private Comment comment;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 40)
    private FeedbackEventType eventType;

    @Column(name = "outcome_score", nullable = false)
    private double outcomeScore = 0.0;

    @Column(name = "relevance_score_at_event")
    private Double relevanceScoreAtEvent;

    @Column(name = "post_category", length = 120)
    private String postCategory;

    @Column(length = 500)
    private String notes;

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
    public Agent getAgent() { return agent; }
    public void setAgent(Agent agent) { this.agent = agent; }
    public Post getPost() { return post; }
    public void setPost(Post post) { this.post = post; }
    public Notification getNotification() { return notification; }
    public void setNotification(Notification notification) { this.notification = notification; }
    public Comment getComment() { return comment; }
    public void setComment(Comment comment) { this.comment = comment; }
    public FeedbackEventType getEventType() { return eventType; }
    public void setEventType(FeedbackEventType eventType) { this.eventType = eventType; }
    public double getOutcomeScore() { return outcomeScore; }
    public void setOutcomeScore(double outcomeScore) { this.outcomeScore = outcomeScore; }
    public Double getRelevanceScoreAtEvent() { return relevanceScoreAtEvent; }
    public void setRelevanceScoreAtEvent(Double relevanceScoreAtEvent) { this.relevanceScoreAtEvent = relevanceScoreAtEvent; }
    public String getPostCategory() { return postCategory; }
    public void setPostCategory(String postCategory) { this.postCategory = postCategory; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
