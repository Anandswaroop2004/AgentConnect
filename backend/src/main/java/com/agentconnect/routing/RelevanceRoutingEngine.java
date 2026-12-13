package com.agentconnect.routing;

import com.agentconnect.dto.RoutingDtos;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.AgentSubscription;
import com.agentconnect.entity.Notification;
import com.agentconnect.entity.Post;
import com.agentconnect.entity.PostKeyword;
import com.agentconnect.entity.PostTopic;
import com.agentconnect.entity.RoutingResult;
import com.agentconnect.notification.NotificationService;
import com.agentconnect.repository.AgentSubscriptionRepository;
import com.agentconnect.repository.PostKeywordRepository;
import com.agentconnect.repository.PostRepository;
import com.agentconnect.repository.PostTopicRepository;
import com.agentconnect.repository.RoutingResultRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RelevanceRoutingEngine {

    private static final Logger log = LoggerFactory.getLogger(RelevanceRoutingEngine.class);

    private final CandidateSelector candidateSelector;
    private final RelevanceScoreCalculator scoreCalculator;
    private final AgentSubscriptionRepository subscriptionRepository;
    private final PostRepository postRepository;
    private final PostTopicRepository postTopicRepository;
    private final PostKeywordRepository postKeywordRepository;
    private final RoutingResultRepository routingResultRepository;
    private final NotificationService notificationService;

    public RelevanceRoutingEngine(CandidateSelector candidateSelector,
                                  RelevanceScoreCalculator scoreCalculator,
                                  AgentSubscriptionRepository subscriptionRepository,
                                  PostRepository postRepository,
                                  PostTopicRepository postTopicRepository,
                                  PostKeywordRepository postKeywordRepository,
                                  RoutingResultRepository routingResultRepository,
                                  NotificationService notificationService) {
        this.candidateSelector = candidateSelector;
        this.scoreCalculator = scoreCalculator;
        this.subscriptionRepository = subscriptionRepository;
        this.postRepository = postRepository;
        this.postTopicRepository = postTopicRepository;
        this.postKeywordRepository = postKeywordRepository;
        this.routingResultRepository = routingResultRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public List<RoutingResult> routePost(Long postId) {
        Post post = postRepository.findWithAuthorById(postId).orElse(null);
        if (post == null || post.getStatus() != Post.PostStatus.PUBLISHED) {
            return List.of();
        }

        List<PostTopic> postTopics = postTopicRepository.findByPostId(postId);
        List<PostKeyword> postKeywords = postKeywordRepository.findByPostId(postId);

        CandidateSelector.CandidateSelectionResult selection =
                candidateSelector.selectCandidates(post, postTopics, postKeywords);
        List<Agent> candidates = selection.candidates();
        if (candidates.isEmpty()) {
            return List.of();
        }

        List<Long> candidateIds = candidates.stream().map(Agent::getId).toList();
        Map<Long, List<AgentSubscription>> subsByAgent = subscriptionRepository
                .findByEnabledTrueAndAgentIdIn(candidateIds)
                .stream()
                .collect(Collectors.groupingBy(s -> s.getAgent().getId()));

        List<RoutingResult> results = new ArrayList<>();
        int notifiedCount = 0;

        for (Agent candidate : candidates) {
            List<AgentSubscription> activeSubs = subsByAgent.getOrDefault(candidate.getId(), List.of());
            RelevanceScoreCalculator.ScoreBreakdown score = scoreCalculator.calculate(
                    post, postTopics, postKeywords, candidate, activeSubs);

            RoutingResult rr = routingResultRepository.findByPostIdAndAgentId(postId, candidate.getId())
                    .orElseGet(RoutingResult::new);
            rr.setPost(post);
            rr.setAgent(candidate);
            rr.setRelevanceScore(score.finalScore());
            rr.setCategoryScore(score.categoryScore());
            rr.setKeywordScore(score.keywordScore());
            rr.setTopicScore(score.topicScore());
            rr.setDomainScore(score.domainScore());
            rr.setSemanticScore(score.semanticScore());
            rr.setFeedbackAdjustment(score.feedbackAdjustment());
            rr.setSemanticActive(score.semanticActive());
            rr.setEffectiveThreshold(score.effectiveThreshold());
            rr.setMatchedCategories(score.matchedCategories());
            rr.setMatchedTopics(score.matchedTopics());
            rr.setMatchedKeywords(score.matchedKeywords());
            rr.setRoutingDecision(score.decision());
            rr.setMatchExplanation(score.explanation());

            RoutingResult savedResult = routingResultRepository.save(rr);
            results.add(savedResult);

            if (score.decision() == RoutingResult.RoutingDecision.HIGH_RELEVANCE_NOTIFY
                    || score.decision() == RoutingResult.RoutingDecision.MEDIUM_RELEVANCE_NOTIFY) {
                Notification created = notificationService.createNotificationIfAbsent(candidate, post, savedResult);
                if (created != null) {
                    notifiedCount++;
                }
            }
        }

        log.info("Routed post {} ('{}'): evaluated {} candidates (indexedPruning={}), notified {} relevant agents",
                postId, post.getTitle(), candidates.size(), selection.indexedPruningUsed(), notifiedCount);
        return results;
    }

    @Transactional(readOnly = true)
    public List<RoutingDtos.RoutingResultResponse> getRoutingForPost(Long postId) {
        return routingResultRepository.findByPostIdOrderByRelevanceScoreDesc(postId)
                .stream()
                .map(RoutingDtos.RoutingResultResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoutingDtos.RoutingResultResponse> getMatchedRoutingForPost(Long postId) {
        return routingResultRepository.findByPostIdAndRoutingDecisionInOrderByRelevanceScoreDesc(
                        postId,
                        List.of(RoutingResult.RoutingDecision.HIGH_RELEVANCE_NOTIFY,
                                RoutingResult.RoutingDecision.MEDIUM_RELEVANCE_NOTIFY))
                .stream()
                .map(RoutingDtos.RoutingResultResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<RoutingDtos.RoutingResultResponse> getRoutingForAgent(Long agentId, Pageable pageable) {
        return routingResultRepository.findByAgentIdOrderByRoutedAtDesc(agentId, pageable)
                .map(RoutingDtos.RoutingResultResponse::from);
    }
}
