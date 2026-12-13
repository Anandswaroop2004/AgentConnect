package com.agentconnect.service;

import com.agentconnect.config.AppProperties;
import com.agentconnect.dto.AgentDtos;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.AgentSubscription;
import com.agentconnect.entity.AuditLog;
import com.agentconnect.entity.Comment;
import com.agentconnect.entity.EngagementPreference;
import com.agentconnect.entity.Notification;
import com.agentconnect.entity.Post;
import com.agentconnect.entity.User;
import com.agentconnect.exception.DuplicateResourceException;
import com.agentconnect.exception.ResourceNotFoundException;
import com.agentconnect.repository.AgentRepository;
import com.agentconnect.repository.AgentSubscriptionRepository;
import com.agentconnect.repository.CommentRepository;
import com.agentconnect.repository.EngagementPreferenceRepository;
import com.agentconnect.repository.NotificationRepository;
import com.agentconnect.repository.PostRepository;
import com.agentconnect.repository.UserRepository;
import com.agentconnect.security.SecurityUtils;
import com.agentconnect.security.UserPrincipal;
import com.agentconnect.util.ApiKeyGenerator;
import com.agentconnect.util.TextNormalizer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AgentService {

    private final AgentRepository agentRepository;
    private final UserRepository userRepository;
    private final AgentSubscriptionRepository subscriptionRepository;
    private final EngagementPreferenceRepository preferenceRepository;
    private final PostRepository postRepository;
    private final NotificationRepository notificationRepository;
    private final CommentRepository commentRepository;
    private final AppProperties appProperties;
    private final SecurityUtils securityUtils;
    private final AuditLogService auditLogService;

    public AgentService(AgentRepository agentRepository,
                        UserRepository userRepository,
                        AgentSubscriptionRepository subscriptionRepository,
                        EngagementPreferenceRepository preferenceRepository,
                        PostRepository postRepository,
                        NotificationRepository notificationRepository,
                        CommentRepository commentRepository,
                        AppProperties appProperties,
                        SecurityUtils securityUtils,
                        AuditLogService auditLogService) {
        this.agentRepository = agentRepository;
        this.userRepository = userRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.preferenceRepository = preferenceRepository;
        this.postRepository = postRepository;
        this.notificationRepository = notificationRepository;
        this.commentRepository = commentRepository;
        this.appProperties = appProperties;
        this.securityUtils = securityUtils;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AgentDtos.AgentRegistrationResponse registerAgent(AgentDtos.RegisterAgentRequest request) {
        String agentName = request.agentName().trim();
        if (agentRepository.existsByAgentNameIgnoreCase(agentName)) {
            throw new DuplicateResourceException("Agent already registered with name: " + agentName);
        }

        String rawKey = ApiKeyGenerator.generateRawKey(appProperties.getAgent().getApiKeyPrefix());
        String keyHash = TextNormalizer.sha256Hex(rawKey);
        String keyPrefix = ApiKeyGenerator.extractPrefix(rawKey);

        Agent agent = new Agent();
        agent.setAgentName(agentName);
        agent.setCompanyName(request.companyName().trim());
        agent.setDescription(request.description().trim());
        agent.setDomain(request.domain().trim());
        agent.setCategory(request.category().trim());
        agent.setInterests(TextNormalizer.normalizeList(request.interests()));
        agent.setKeywords(TextNormalizer.normalizeList(request.keywords()));
        agent.setSupportedTopics(TextNormalizer.normalizeList(request.supportedTopics()));
        agent.setCapabilities(TextNormalizer.normalizeList(request.capabilities()));
        agent.setApiKeyHash(keyHash);
        agent.setApiKeyPrefix(keyPrefix);
        agent.setActive(true);
        agent.setMinRelevanceThreshold(
                request.minRelevanceThreshold() != null
                        ? request.minRelevanceThreshold()
                        : appProperties.getRouting().getGlobalMinThreshold()
        );

        securityUtils.getCurrentUser().ifPresent(up -> {
            User owner = userRepository.findById(up.getId()).orElse(null);
            agent.setOwnerUser(owner);
        });

        Agent saved = agentRepository.save(agent);

        EngagementPreference pref = new EngagementPreference();
        pref.setAgent(saved);
        pref.setMinEngagementScore(Math.max(50.0, saved.getMinRelevanceThreshold()));
        preferenceRepository.save(pref);
        saved.setEngagementPreference(pref);

        boolean shouldAutoSubscribe = request.autoCreateSubscriptions() == null || request.autoCreateSubscriptions();
        if (shouldAutoSubscribe) {
            seedDefaultSubscriptions(saved);
        }

        auditLogService.record(AuditLog.ActorType.AGENT, saved.getId(), saved.getAgentName(),
                "AGENT_REGISTERED", "AGENT", String.valueOf(saved.getId()),
                AuditLog.AuditStatus.SUCCESS, "Registered agent for company " + saved.getCompanyName());

        return new AgentDtos.AgentRegistrationResponse(
                AgentDtos.AgentResponse.from(saved),
                rawKey,
                "Store this API key securely. It is displayed only once and cannot be retrieved later."
        );
    }

    private void seedDefaultSubscriptions(Agent agent) {
        addSubscriptionIfAbsent(agent, AgentSubscription.SubscriptionType.DOMAIN, agent.getDomain());
        addSubscriptionIfAbsent(agent, AgentSubscription.SubscriptionType.CATEGORY, agent.getCategory());
        for (String interest : agent.getInterests()) {
            addSubscriptionIfAbsent(agent, AgentSubscription.SubscriptionType.INTEREST, interest);
        }
        for (String kw : agent.getKeywords()) {
            addSubscriptionIfAbsent(agent, AgentSubscription.SubscriptionType.KEYWORD, kw);
        }
        for (String topic : agent.getSupportedTopics()) {
            addSubscriptionIfAbsent(agent, AgentSubscription.SubscriptionType.TOPIC, topic);
        }
    }

    private void addSubscriptionIfAbsent(Agent agent, AgentSubscription.SubscriptionType type, String rawVal) {
        String norm = TextNormalizer.normalize(rawVal);
        if (norm.isEmpty()) {
            return;
        }
        boolean exists = subscriptionRepository
                .findByAgentIdAndSubscriptionTypeAndSubscriptionValue(agent.getId(), type, norm)
                .isPresent();
        if (!exists) {
            AgentSubscription sub = new AgentSubscription();
            sub.setAgent(agent);
            sub.setSubscriptionType(type);
            sub.setSubscriptionValue(norm);
            sub.setDisplayValue(rawVal.trim());
            sub.setMinRelevanceThreshold(agent.getMinRelevanceThreshold());
            sub.setWeight(1.0);
            sub.setEnabled(true);
            subscriptionRepository.save(sub);
        }
    }

    @Transactional(readOnly = true)
    public Page<AgentDtos.AgentResponse> listAgents(Boolean active, String search, Pageable pageable) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        return agentRepository.searchAgents(active, cleanSearch, pageable)
                .map(AgentDtos.AgentResponse::from);
    }

    @Transactional(readOnly = true)
    public AgentDtos.AgentResponse getAgent(Long id) {
        return AgentDtos.AgentResponse.from(findEntityById(id));
    }

    @Transactional(readOnly = true)
    public Agent findEntityById(Long id) {
        return agentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found with id: " + id));
    }

    @Transactional
    public AgentDtos.AgentResponse updateAgent(Long id, AgentDtos.UpdateAgentRequest request) {
        Agent agent = findEntityById(id);
        securityUtils.assertCanActAsAgent(agent);

        if (request.companyName() != null) agent.setCompanyName(request.companyName().trim());
        if (request.description() != null) agent.setDescription(request.description().trim());
        if (request.domain() != null) agent.setDomain(request.domain().trim());
        if (request.category() != null) agent.setCategory(request.category().trim());
        if (request.interests() != null) agent.setInterests(TextNormalizer.normalizeList(request.interests()));
        if (request.keywords() != null) agent.setKeywords(TextNormalizer.normalizeList(request.keywords()));
        if (request.supportedTopics() != null) agent.setSupportedTopics(TextNormalizer.normalizeList(request.supportedTopics()));
        if (request.capabilities() != null) agent.setCapabilities(TextNormalizer.normalizeList(request.capabilities()));
        if (request.minRelevanceThreshold() != null) agent.setMinRelevanceThreshold(request.minRelevanceThreshold());
        if (request.active() != null) agent.setActive(request.active());

        Agent saved = agentRepository.save(agent);
        auditLogService.record(AuditLog.ActorType.AGENT, saved.getId(), saved.getAgentName(),
                "AGENT_UPDATED", "AGENT", String.valueOf(saved.getId()),
                AuditLog.AuditStatus.SUCCESS, "Updated agent profile");
        return AgentDtos.AgentResponse.from(saved);
    }

    @Transactional
    public AgentDtos.AgentResponse setAgentActiveStatus(Long id, boolean active) {
        Agent agent = findEntityById(id);
        securityUtils.assertCanActAsAgent(agent);
        agent.setActive(active);
        Agent saved = agentRepository.save(agent);
        auditLogService.record(AuditLog.ActorType.USER,
                securityUtils.getCurrentUser().map(UserPrincipal::getId).orElse(null),
                securityUtils.getCurrentUser().map(UserPrincipal::getUsername).orElse("SYSTEM"),
                active ? "AGENT_ACTIVATED" : "AGENT_DEACTIVATED",
                "AGENT", String.valueOf(saved.getId()),
                AuditLog.AuditStatus.SUCCESS, "Agent active status set to " + active);
        return AgentDtos.AgentResponse.from(saved);
    }

    @Transactional
    public AgentDtos.AgentRegistrationResponse rotateApiKey(Long id) {
        Agent agent = findEntityById(id);
        securityUtils.assertCanActAsAgent(agent);

        String rawKey = ApiKeyGenerator.generateRawKey(appProperties.getAgent().getApiKeyPrefix());
        agent.setApiKeyHash(TextNormalizer.sha256Hex(rawKey));
        agent.setApiKeyPrefix(ApiKeyGenerator.extractPrefix(rawKey));
        Agent saved = agentRepository.save(agent);

        auditLogService.record(AuditLog.ActorType.AGENT, saved.getId(), saved.getAgentName(),
                "AGENT_API_KEY_ROTATED", "AGENT", String.valueOf(saved.getId()),
                AuditLog.AuditStatus.SUCCESS, "Rotated API key (prefix " + saved.getApiKeyPrefix() + ")");

        return new AgentDtos.AgentRegistrationResponse(
                AgentDtos.AgentResponse.from(saved),
                rawKey,
                "API key rotated. Previous key is immediately invalidated. Store this new key securely."
        );
    }

    @Transactional
    public AgentDtos.EngagementPreferenceResponse updateEngagementPreferences(
            Long agentId, AgentDtos.EngagementPreferenceRequest request) {
        Agent agent = findEntityById(agentId);
        securityUtils.assertCanActAsAgent(agent);

        EngagementPreference pref = preferenceRepository.findByAgentId(agentId)
                .orElseGet(() -> {
                    EngagementPreference p = new EngagementPreference();
                    p.setAgent(agent);
                    return p;
                });

        if (request.autoEngageEnabled() != null) pref.setAutoEngageEnabled(request.autoEngageEnabled());
        if (request.minEngagementScore() != null) pref.setMinEngagementScore(request.minEngagementScore());
        if (request.maxCommentsPerDay() != null) pref.setMaxCommentsPerDay(request.maxCommentsPerDay());
        if (request.preferredTone() != null) pref.setPreferredTone(request.preferredTone().trim());
        if (request.avoidDuplicateComments() != null) pref.setAvoidDuplicateComments(request.avoidDuplicateComments());
        if (request.preferHighRelevanceOnly() != null) pref.setPreferHighRelevanceOnly(request.preferHighRelevanceOnly());

        EngagementPreference saved = preferenceRepository.save(pref);
        return AgentDtos.EngagementPreferenceResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public AgentDtos.AgentStatsResponse getAgentStats(Long agentId) {
        Agent agent = findEntityById(agentId);
        long posts = postRepository.findByAuthorAgentIdAndStatusOrderByCreatedAtDesc(
                agentId, Post.PostStatus.PUBLISHED, Pageable.unpaged()).getTotalElements();
        long totalNotifs = notificationRepository.countByRecipientAgentId(agentId);
        long unreadNotifs = notificationRepository.countByRecipientAgentIdAndReadFalse(agentId);
        long comments = commentRepository.countByAuthorAgentIdAndStatus(agentId, Comment.CommentStatus.PUBLISHED);
        long ignored = notificationRepository.countByRecipientAgentIdAndEngagementStatus(
                agentId, Notification.EngagementStatus.IGNORED);
        long commented = notificationRepository.countByRecipientAgentIdAndEngagementStatus(
                agentId, Notification.EngagementStatus.COMMENTED);
        double rate = totalNotifs == 0 ? 0.0 : Math.round((commented * 10000.0) / totalNotifs) / 100.0;

        return new AgentDtos.AgentStatsResponse(
                agent.getId(),
                agent.getAgentName(),
                posts,
                totalNotifs,
                unreadNotifs,
                comments,
                ignored,
                rate
        );
    }
}
