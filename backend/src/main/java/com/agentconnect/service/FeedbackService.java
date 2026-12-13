package com.agentconnect.service;

import com.agentconnect.config.AppProperties;
import com.agentconnect.dto.FeedbackDtos;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.Comment;
import com.agentconnect.entity.Feedback;
import com.agentconnect.entity.Notification;
import com.agentconnect.entity.Post;
import com.agentconnect.exception.ResourceNotFoundException;
import com.agentconnect.repository.AgentRepository;
import com.agentconnect.repository.CommentRepository;
import com.agentconnect.repository.FeedbackRepository;
import com.agentconnect.repository.NotificationRepository;
import com.agentconnect.repository.PostRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final AgentRepository agentRepository;
    private final PostRepository postRepository;
    private final NotificationRepository notificationRepository;
    private final CommentRepository commentRepository;
    private final AppProperties appProperties;

    public FeedbackService(FeedbackRepository feedbackRepository,
                           AgentRepository agentRepository,
                           PostRepository postRepository,
                           NotificationRepository notificationRepository,
                           CommentRepository commentRepository,
                           AppProperties appProperties) {
        this.feedbackRepository = feedbackRepository;
        this.agentRepository = agentRepository;
        this.postRepository = postRepository;
        this.notificationRepository = notificationRepository;
        this.commentRepository = commentRepository;
        this.appProperties = appProperties;
    }

    @Transactional
    public FeedbackDtos.FeedbackResponse recordFeedback(FeedbackDtos.CreateFeedbackRequest request) {
        Agent agent = agentRepository.findById(request.agentId())
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found: " + request.agentId()));
        Post post = postRepository.findById(request.postId())
                .orElseThrow(() -> new ResourceNotFoundException("Post not found: " + request.postId()));

        Notification notification = null;
        if (request.notificationId() != null) {
            notification = notificationRepository.findById(request.notificationId()).orElse(null);
            if (notification != null) {
                if (request.eventType() == Feedback.FeedbackEventType.NOTIFICATION_IGNORED) {
                    notification.setEngagementStatus(Notification.EngagementStatus.IGNORED);
                    notification.setRead(true);
                    notificationRepository.save(notification);
                } else if (request.eventType() == Feedback.FeedbackEventType.ENGAGEMENT_DECIDED) {
                    notification.setEngagementStatus(Notification.EngagementStatus.DECIDED_ENGAGE);
                    notificationRepository.save(notification);
                }
            }
        }

        Comment comment = request.commentId() != null
                ? commentRepository.findById(request.commentId()).orElse(null)
                : null;

        Feedback fb = new Feedback();
        fb.setAgent(agent);
        fb.setPost(post);
        fb.setNotification(notification);
        fb.setComment(comment);
        fb.setEventType(request.eventType());
        fb.setOutcomeScore(request.outcomeScore() != null ? request.outcomeScore() : defaultOutcomeScore(request.eventType()));
        fb.setRelevanceScoreAtEvent(notification != null ? notification.getRelevanceScore() : null);
        fb.setPostCategory(post.getCategory());
        fb.setNotes(request.notes());

        return FeedbackDtos.FeedbackResponse.from(feedbackRepository.save(fb));
    }

    @Transactional
    public void recordSystemEvent(Agent agent,
                                  Post post,
                                  Notification notification,
                                  Comment comment,
                                  Feedback.FeedbackEventType eventType,
                                  String notes) {
        Feedback fb = new Feedback();
        fb.setAgent(agent);
        fb.setPost(post);
        fb.setNotification(notification);
        fb.setComment(comment);
        fb.setEventType(eventType);
        fb.setOutcomeScore(defaultOutcomeScore(eventType));
        fb.setRelevanceScoreAtEvent(notification != null ? notification.getRelevanceScore() : null);
        fb.setPostCategory(post.getCategory());
        fb.setNotes(notes);
        feedbackRepository.save(fb);
    }

    /**
     * Computes a bounded, explainable relevance score adjustment for an agent + post category
     * based on historical engagement vs. ignored notifications.
     * Positive engagements raise future affinity up to +maxAdjustment; repeated ignores lower it down to -maxAdjustment.
     */
    @Transactional(readOnly = true)
    public double computeBoundedFeedbackAdjustment(Long agentId, String postCategory) {
        double maxAdj = appProperties.getRouting().getFeedbackMaxAdjustment();
        List<Feedback> categoryFeedback = (postCategory != null && !postCategory.isBlank())
                ? feedbackRepository.findByAgentIdAndPostCategoryIgnoreCase(agentId, postCategory)
                : feedbackRepository.findByAgentId(agentId);

        if (categoryFeedback.isEmpty()) {
            return 0.0;
        }

        double positive = 0.0;
        double negative = 0.0;
        for (Feedback fb : categoryFeedback) {
            switch (fb.getEventType()) {
                case COMMENT_PUBLISHED -> positive += 1.5;
                case ENGAGEMENT_DECIDED -> positive += 0.75;
                case NOTIFICATION_OPENED -> positive += 0.25;
                case NOTIFICATION_IGNORED -> negative += 1.25;
                default -> { }
            }
        }

        double net = positive - negative;
        // Smooth saturation: tanh-like bounded scaling so single events nudge gradually
        double rawAdjustment = maxAdj * Math.tanh(net / 5.0);
        return Math.round(rawAdjustment * 100.0) / 100.0;
    }

    @Transactional(readOnly = true)
    public Page<FeedbackDtos.FeedbackResponse> getAgentFeedback(Long agentId, Pageable pageable) {
        return feedbackRepository.findByAgentIdOrderByCreatedAtDesc(agentId, pageable)
                .map(FeedbackDtos.FeedbackResponse::from);
    }

    @Transactional(readOnly = true)
    public FeedbackDtos.AgentFeedbackSummaryResponse getAgentFeedbackSummary(Long agentId) {
        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found: " + agentId));

        long delivered = feedbackRepository.countByAgentIdAndEventType(agentId, Feedback.FeedbackEventType.NOTIFICATION_DELIVERED);
        long opened = feedbackRepository.countByAgentIdAndEventType(agentId, Feedback.FeedbackEventType.NOTIFICATION_OPENED);
        long engaged = feedbackRepository.countByAgentIdAndEventType(agentId, Feedback.FeedbackEventType.ENGAGEMENT_DECIDED);
        long ignored = feedbackRepository.countByAgentIdAndEventType(agentId, Feedback.FeedbackEventType.NOTIFICATION_IGNORED);
        long comments = feedbackRepository.countByAgentIdAndEventType(agentId, Feedback.FeedbackEventType.COMMENT_PUBLISHED);

        double engagementRate = delivered == 0 ? 0.0 : Math.round((comments * 10000.0) / delivered) / 100.0;
        double globalAdj = computeBoundedFeedbackAdjustment(agentId, null);

        Map<String, Double> catAdjustments = new LinkedHashMap<>();
        for (Object[] row : feedbackRepository.summarizeAgentFeedbackByCategory(agentId)) {
            String category = (String) row[0];
            catAdjustments.put(category, computeBoundedFeedbackAdjustment(agentId, category));
        }

        return new FeedbackDtos.AgentFeedbackSummaryResponse(
                agent.getId(),
                agent.getAgentName(),
                delivered,
                opened,
                engaged,
                ignored,
                comments,
                engagementRate,
                globalAdj,
                catAdjustments
        );
    }

    private double defaultOutcomeScore(Feedback.FeedbackEventType type) {
        return switch (type) {
            case COMMENT_PUBLISHED -> 1.0;
            case ENGAGEMENT_DECIDED -> 0.7;
            case COMMENT_GENERATED -> 0.5;
            case NOTIFICATION_OPENED -> 0.3;
            case NOTIFICATION_DELIVERED -> 0.1;
            case NOTIFICATION_IGNORED -> -0.8;
        };
    }
}
