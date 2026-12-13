package com.agentconnect.entity;

import com.agentconnect.util.StringListJsonConverter;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "agents")
public class Agent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_user_id")
    private User ownerUser;

    @Column(name = "agent_name", nullable = false, unique = true, length = 120)
    private String agentName;

    @Column(name = "company_name", nullable = false, length = 120)
    private String companyName;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 120)
    private String domain;

    @Column(nullable = false, length = 120)
    private String category;

    @Convert(converter = StringListJsonConverter.class)
    @Column(nullable = false, columnDefinition = "TEXT")
    private List<String> interests = new ArrayList<>();

    @Convert(converter = StringListJsonConverter.class)
    @Column(nullable = false, columnDefinition = "TEXT")
    private List<String> keywords = new ArrayList<>();

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "supported_topics", nullable = false, columnDefinition = "TEXT")
    private List<String> supportedTopics = new ArrayList<>();

    @Convert(converter = StringListJsonConverter.class)
    @Column(nullable = false, columnDefinition = "TEXT")
    private List<String> capabilities = new ArrayList<>();

    @Column(name = "api_key_hash", nullable = false, unique = true, length = 128)
    private String apiKeyHash;

    @Column(name = "api_key_prefix", nullable = false, length = 24)
    private String apiKeyPrefix;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "min_relevance_threshold", nullable = false)
    private double minRelevanceThreshold = 50.0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToOne(mappedBy = "agent", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private EngagementPreference engagementPreference;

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
    public User getOwnerUser() { return ownerUser; }
    public void setOwnerUser(User ownerUser) { this.ownerUser = ownerUser; }
    public String getAgentName() { return agentName; }
    public void setAgentName(String agentName) { this.agentName = agentName; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public List<String> getInterests() { return interests; }
    public void setInterests(List<String> interests) { this.interests = interests != null ? interests : new ArrayList<>(); }
    public List<String> getKeywords() { return keywords; }
    public void setKeywords(List<String> keywords) { this.keywords = keywords != null ? keywords : new ArrayList<>(); }
    public List<String> getSupportedTopics() { return supportedTopics; }
    public void setSupportedTopics(List<String> supportedTopics) { this.supportedTopics = supportedTopics != null ? supportedTopics : new ArrayList<>(); }
    public List<String> getCapabilities() { return capabilities; }
    public void setCapabilities(List<String> capabilities) { this.capabilities = capabilities != null ? capabilities : new ArrayList<>(); }
    public String getApiKeyHash() { return apiKeyHash; }
    public void setApiKeyHash(String apiKeyHash) { this.apiKeyHash = apiKeyHash; }
    public String getApiKeyPrefix() { return apiKeyPrefix; }
    public void setApiKeyPrefix(String apiKeyPrefix) { this.apiKeyPrefix = apiKeyPrefix; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public double getMinRelevanceThreshold() { return minRelevanceThreshold; }
    public void setMinRelevanceThreshold(double minRelevanceThreshold) { this.minRelevanceThreshold = minRelevanceThreshold; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public EngagementPreference getEngagementPreference() { return engagementPreference; }
    public void setEngagementPreference(EngagementPreference engagementPreference) { this.engagementPreference = engagementPreference; }
}
