package com.agentconnect.repository;

import com.agentconnect.entity.AgentSubscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AgentSubscriptionRepository extends JpaRepository<AgentSubscription, Long> {

    List<AgentSubscription> findByAgentIdOrderBySubscriptionTypeAscDisplayValueAsc(Long agentId);

    List<AgentSubscription> findByAgentIdAndEnabledTrue(Long agentId);

    List<AgentSubscription> findByEnabledTrueAndAgentIdIn(Collection<Long> agentIds);

    Optional<AgentSubscription> findByAgentIdAndSubscriptionTypeAndSubscriptionValue(
            Long agentId,
            AgentSubscription.SubscriptionType subscriptionType,
            String subscriptionValue);

    @Query("""
           SELECT DISTINCT s.agent.id FROM AgentSubscription s
           WHERE s.enabled = true
             AND s.agent.active = true
             AND s.agent.id <> :authorAgentId
             AND s.subscriptionValue IN :normalizedTerms
           """)
    List<Long> findCandidateAgentIdsBySubscriptionValues(@Param("authorAgentId") Long authorAgentId,
                                                         @Param("normalizedTerms") Collection<String> normalizedTerms);
}
