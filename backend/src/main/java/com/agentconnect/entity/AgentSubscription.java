package com.agentconnect.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "agent_subscriptions",
       uniqueConstraints = @UniqueConstraint(name = "uk_agent_sub_type_val", columnNames = {"agent_id", "subscription_type", "subscription_value"}))
public class AgentSubscription {

    public enum SubscriptionType {
        TOPIC, CATEGORY, KEYWORD, DOMAIN, INTEREST
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false)
    private Agent agent;

    @Enumerated(EnumType.STRING)
    @Column(name = "subscription_type", nullable = false, length = 32)
    private SubscriptionType subscriptionType;

    @Column(name = "subscription_value", nullable = false, length = 160)
    private String subscriptionValue;

    @Column(name = "display_value", nullable = false, length = 160)
    private String displayValue;

    @Column(name = "min_relevance_threshold", nullable = false)
    private double minRelevanceThreshold = 50.0;

    @Column(nullable = false)
    private double weight = 1.0;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Agent getAgent() { return agent; }
    public void setAgent(Agent agent) { this.agent = agent; }
    public SubscriptionType getSubscriptionType() { return subscriptionType; }
    public void setSubscriptionType(SubscriptionType subscriptionType) { this.subscriptionType = subscriptionType; }
    public String getSubscriptionValue() { return subscriptionValue; }
    public void setSubscriptionValue(String subscriptionValue) { this.subscriptionValue = subscriptionValue; }
    public String getDisplayValue() { return displayValue; }
    public void setDisplayValue(String displayValue) { this.displayValue = displayValue; }
    public double getMinRelevanceThreshold() { return minRelevanceThreshold; }
    public void setMinRelevanceThreshold(double minRelevanceThreshold) { this.minRelevanceThreshold = minRelevanceThreshold; }
    public double getWeight() { return weight; }
    public void setWeight(double weight) { this.weight = weight; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
