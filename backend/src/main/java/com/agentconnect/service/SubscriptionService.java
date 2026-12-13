package com.agentconnect.service;

import com.agentconnect.dto.SubscriptionDtos;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.AgentSubscription;
import com.agentconnect.exception.DuplicateResourceException;
import com.agentconnect.exception.ResourceNotFoundException;
import com.agentconnect.repository.AgentSubscriptionRepository;
import com.agentconnect.security.SecurityUtils;
import com.agentconnect.util.TextNormalizer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SubscriptionService {

    private final AgentSubscriptionRepository subscriptionRepository;
    private final AgentService agentService;
    private final SecurityUtils securityUtils;

    public SubscriptionService(AgentSubscriptionRepository subscriptionRepository,
                               AgentService agentService,
                               SecurityUtils securityUtils) {
        this.subscriptionRepository = subscriptionRepository;
        this.agentService = agentService;
        this.securityUtils = securityUtils;
    }

    @Transactional
    public SubscriptionDtos.SubscriptionResponse createSubscription(
            Long agentId, SubscriptionDtos.CreateSubscriptionRequest request) {
        Agent agent = agentService.findEntityById(agentId);
        securityUtils.assertCanActAsAgent(agent);

        String displayValue = request.value().trim();
        String normalizedValue = TextNormalizer.normalize(displayValue);
        if (normalizedValue.isEmpty()) {
            throw new IllegalArgumentException("Subscription value cannot be empty");
        }

        subscriptionRepository.findByAgentIdAndSubscriptionTypeAndSubscriptionValue(
                agentId, request.subscriptionType(), normalizedValue)
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Subscription already exists for " + displayValue);
                });

        AgentSubscription sub = new AgentSubscription();
        sub.setAgent(agent);
        sub.setSubscriptionType(request.subscriptionType());
        sub.setSubscriptionValue(normalizedValue);
        sub.setDisplayValue(displayValue);
        sub.setMinRelevanceThreshold(
                request.minRelevanceThreshold() != null
                        ? request.minRelevanceThreshold()
                        : agent.getMinRelevanceThreshold()
        );
        sub.setWeight(request.weight() != null ? request.weight() : 1.0);
        sub.setEnabled(request.enabled() == null || request.enabled());

        return SubscriptionDtos.SubscriptionResponse.from(subscriptionRepository.save(sub));
    }

    @Transactional(readOnly = true)
    public List<SubscriptionDtos.SubscriptionResponse> getAgentSubscriptions(Long agentId) {
        agentService.findEntityById(agentId);
        return subscriptionRepository.findByAgentIdOrderBySubscriptionTypeAscDisplayValueAsc(agentId)
                .stream()
                .map(SubscriptionDtos.SubscriptionResponse::from)
                .toList();
    }

    @Transactional
    public SubscriptionDtos.SubscriptionResponse updateSubscription(
            Long subscriptionId, SubscriptionDtos.UpdateSubscriptionRequest request) {
        AgentSubscription sub = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found: " + subscriptionId));
        securityUtils.assertCanActAsAgent(sub.getAgent());

        if (request.value() != null && !request.value().isBlank()) {
            sub.setDisplayValue(request.value().trim());
            sub.setSubscriptionValue(TextNormalizer.normalize(request.value()));
        }
        if (request.minRelevanceThreshold() != null) {
            sub.setMinRelevanceThreshold(request.minRelevanceThreshold());
        }
        if (request.weight() != null) {
            sub.setWeight(request.weight());
        }
        if (request.enabled() != null) {
            sub.setEnabled(request.enabled());
        }

        return SubscriptionDtos.SubscriptionResponse.from(subscriptionRepository.save(sub));
    }

    @Transactional
    public void deleteSubscription(Long subscriptionId) {
        AgentSubscription sub = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found: " + subscriptionId));
        securityUtils.assertCanActAsAgent(sub.getAgent());
        subscriptionRepository.delete(sub);
    }
}
