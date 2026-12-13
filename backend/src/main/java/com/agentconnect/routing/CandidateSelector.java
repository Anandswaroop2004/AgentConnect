package com.agentconnect.routing;

import com.agentconnect.entity.Agent;
import com.agentconnect.entity.Post;
import com.agentconnect.entity.PostKeyword;
import com.agentconnect.entity.PostTopic;
import com.agentconnect.repository.AgentRepository;
import com.agentconnect.repository.AgentSubscriptionRepository;
import com.agentconnect.util.TextNormalizer;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class CandidateSelector {

    private static final int FULL_AUDIT_AGENT_THRESHOLD = 50;

    private final AgentSubscriptionRepository subscriptionRepository;
    private final AgentRepository agentRepository;

    public CandidateSelector(AgentSubscriptionRepository subscriptionRepository,
                             AgentRepository agentRepository) {
        this.subscriptionRepository = subscriptionRepository;
        this.agentRepository = agentRepository;
    }

    public record CandidateSelectionResult(
            List<Agent> candidates,
            boolean indexedPruningUsed
    ) {}

    public CandidateSelectionResult selectCandidates(Post post,
                                                     List<PostTopic> topics,
                                                     List<PostKeyword> keywords) {
        Long authorId = post.getAuthorAgent().getId();
        long activeCount = agentRepository.countByActiveTrue();

        Set<String> lookupTerms = new LinkedHashSet<>();
        addTermAndTokens(lookupTerms, post.getCategory());
        addTermAndTokens(lookupTerms, post.getDomain());
        for (PostTopic t : topics) {
            addTermAndTokens(lookupTerms, t.getTopic());
        }
        for (PostKeyword k : keywords) {
            addTermAndTokens(lookupTerms, k.getKeyword());
        }
        for (String tag : post.getTags()) {
            addTermAndTokens(lookupTerms, tag);
        }
        lookupTerms.addAll(TextNormalizer.tokenize(post.getTitle()));
        lookupTerms.addAll(TextNormalizer.tokenize(post.getContent()));

        List<Long> subCandidateIds = lookupTerms.isEmpty()
                ? List.of(-1L)
                : subscriptionRepository.findCandidateAgentIdsBySubscriptionValues(authorId, lookupTerms);

        if (subCandidateIds.isEmpty()) {
            subCandidateIds = List.of(-1L);
        }

        if (activeCount <= FULL_AUDIT_AGENT_THRESHOLD) {
            // For small clusters (<=50 active agents), evaluate all active non-author agents
            // so routing_results also records transparent BELOW_THRESHOLD_SKIP audit rows.
            return new CandidateSelectionResult(agentRepository.findAllActiveExcept(authorId), false);
        }

        List<Agent> pruned = agentRepository.findCandidateAgents(
                authorId, subCandidateIds, post.getCategory(), post.getDomain());
        return new CandidateSelectionResult(pruned, true);
    }

    private void addTermAndTokens(Set<String> target, String value) {
        String norm = TextNormalizer.normalize(value);
        if (!norm.isEmpty()) {
            target.add(norm);
            target.addAll(TextNormalizer.tokenize(norm));
        }
    }
}
