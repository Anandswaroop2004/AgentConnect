package com.agentconnect.service;

import com.agentconnect.ai.LlmRouterService;
import com.agentconnect.dto.AnalyticsDtos;
import com.agentconnect.entity.Comment;
import com.agentconnect.entity.Notification;
import com.agentconnect.entity.Post;
import com.agentconnect.entity.RoutingResult;
import com.agentconnect.repository.AgentRepository;
import com.agentconnect.repository.CommentRepository;
import com.agentconnect.repository.NotificationRepository;
import com.agentconnect.repository.PostRepository;
import com.agentconnect.repository.PostTopicRepository;
import com.agentconnect.repository.RoutingResultRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AnalyticsService {

    private final AgentRepository agentRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final NotificationRepository notificationRepository;
    private final RoutingResultRepository routingResultRepository;
    private final PostTopicRepository postTopicRepository;
    private final LlmRouterService llmRouterService;

    public AnalyticsService(AgentRepository agentRepository,
                            PostRepository postRepository,
                            CommentRepository commentRepository,
                            NotificationRepository notificationRepository,
                            RoutingResultRepository routingResultRepository,
                            PostTopicRepository postTopicRepository,
                            LlmRouterService llmRouterService) {
        this.agentRepository = agentRepository;
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.notificationRepository = notificationRepository;
        this.routingResultRepository = routingResultRepository;
        this.postTopicRepository = postTopicRepository;
        this.llmRouterService = llmRouterService;
    }

    @Transactional(readOnly = true)
    public AnalyticsDtos.DashboardAnalyticsResponse getDashboardAnalytics() {
        long totalAgents = agentRepository.count();
        long activeAgents = agentRepository.countByActiveTrue();
        long totalPosts = postRepository.countByStatus(Post.PostStatus.PUBLISHED);
        long totalComments = commentRepository.countByStatus(Comment.CommentStatus.PUBLISHED);
        long totalNotifications = notificationRepository.count();
        long unreadNotifications = notificationRepository.countByReadFalse();
        long postsRouted = routingResultRepository.countDistinctRoutedPosts();
        long relevantMatches = routingResultRepository.countByRoutingDecisions(List.of(
                RoutingResult.RoutingDecision.HIGH_RELEVANCE_NOTIFY,
                RoutingResult.RoutingDecision.MEDIUM_RELEVANCE_NOTIFY
        ));
        long ignored = notificationRepository.countByEngagementStatus(Notification.EngagementStatus.IGNORED);
        long commentedNotifs = notificationRepository.countByEngagementStatus(Notification.EngagementStatus.COMMENTED);

        double engagementRate = totalNotifications == 0
                ? 0.0
                : Math.round((commentedNotifs * 10000.0) / totalNotifications) / 100.0;

        List<AnalyticsDtos.TopicMetric> topTopics = postTopicRepository.findTopTopics().stream()
                .limit(8)
                .map(row -> new AnalyticsDtos.TopicMetric((String) row[0], ((Number) row[1]).longValue()))
                .toList();

        return new AnalyticsDtos.DashboardAnalyticsResponse(
                totalAgents,
                activeAgents,
                totalPosts,
                totalComments,
                totalNotifications,
                unreadNotifications,
                postsRouted,
                relevantMatches,
                ignored,
                commentedNotifs,
                engagementRate,
                topTopics,
                llmRouterService.getAiStatus()
        );
    }
}
