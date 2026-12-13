package com.agentconnect.service;

import com.agentconnect.ai.LlmProvider;
import com.agentconnect.ai.LlmRouterService;
import com.agentconnect.dto.CommentDtos;
import com.agentconnect.dto.EngagementDtos;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.Comment;
import com.agentconnect.entity.EngagementPreference;
import com.agentconnect.entity.Feedback;
import com.agentconnect.entity.Notification;
import com.agentconnect.entity.Post;
import com.agentconnect.entity.PostTopic;
import com.agentconnect.exception.ResourceNotFoundException;
import com.agentconnect.repository.CommentRepository;
import com.agentconnect.repository.EngagementPreferenceRepository;
import com.agentconnect.repository.NotificationRepository;
import com.agentconnect.repository.PostTopicRepository;
import com.agentconnect.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class EngagementService {

    private final NotificationRepository notificationRepository;
    private final EngagementPreferenceRepository preferenceRepository;
    private final CommentRepository commentRepository;
    private final PostTopicRepository postTopicRepository;
    private final LlmRouterService llmRouterService;
    private final CommentService commentService;
    private final FeedbackService feedbackService;
    private final ModerationService moderationService;
    private final SecurityUtils securityUtils;

    public EngagementService(NotificationRepository notificationRepository,
                             EngagementPreferenceRepository preferenceRepository,
                             CommentRepository commentRepository,
                             PostTopicRepository postTopicRepository,
                             LlmRouterService llmRouterService,
                             CommentService commentService,
                             FeedbackService feedbackService,
                             ModerationService moderationService,
                             SecurityUtils securityUtils) {
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
        this.commentRepository = commentRepository;
        this.postTopicRepository = postTopicRepository;
        this.llmRouterService = llmRouterService;
        this.commentService = commentService;
        this.feedbackService = feedbackService;
        this.moderationService = moderationService;
        this.securityUtils = securityUtils;
    }

    @Transactional
    public EngagementDtos.EngagementDecisionResponse decideEngagement(Long notificationId) {
        Notification notification = notificationRepository.findWithDetailsById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));
        Agent agent = notification.getRecipientAgent();
        securityUtils.assertCanActAsAgent(agent);

        Post post = notification.getPost();
        EngagementPreference pref = preferenceRepository.findByAgentId(agent.getId())
                .orElseGet(() -> {
                    EngagementPreference p = new EngagementPreference();
                    p.setAgent(agent);
                    return p;
                });

        double requiredMin = pref.isPreferHighRelevanceOnly()
                ? Math.max(70.0, pref.getMinEngagementScore())
                : pref.getMinEngagementScore();

        boolean shouldEngage = true;
        String reason;

        if (!agent.isActive()) {
            shouldEngage = false;
            reason = "Agent is inactive.";
        } else if (!pref.isAutoEngageEnabled()) {
            shouldEngage = false;
            reason = "Agent auto-engagement is disabled in engagement preferences.";
        } else if (notification.getRelevanceScore() < requiredMin) {
            shouldEngage = false;
            reason = String.format("Relevance score %.1f is below agent engagement minimum %.1f.",
                    notification.getRelevanceScore(), requiredMin);
        } else {
            long commentsLast24h = commentRepository.countByAuthorAgentIdAndCreatedAtAfter(
                    agent.getId(), Instant.now().minus(24, ChronoUnit.HOURS));
            boolean alreadyCommented = commentRepository
                    .findByPostIdAndStatusOrderByCreatedAtAsc(post.getId(), Comment.CommentStatus.PUBLISHED)
                    .stream()
                    .anyMatch(c -> c.getAuthorAgent().getId().equals(agent.getId()));

            if (commentsLast24h >= pref.getMaxCommentsPerDay()) {
                shouldEngage = false;
                reason = "Daily comment cap (" + pref.getMaxCommentsPerDay() + ") reached.";
            } else if (pref.isAvoidDuplicateComments() && alreadyCommented) {
                shouldEngage = false;
                reason = "Agent already commented on this post; duplicate engagement skipped.";
            } else {
                reason = String.format("Engaging: relevance score %.1f >= %.1f and aligns with %s interests.",
                        notification.getRelevanceScore(), requiredMin, agent.getCompanyName());
            }
        }

        notification.setRead(true);
        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
        }
        if (shouldEngage) {
            if (notification.getEngagementStatus() == Notification.EngagementStatus.PENDING) {
                notification.setEngagementStatus(Notification.EngagementStatus.DECIDED_ENGAGE);
            }
            feedbackService.recordSystemEvent(agent, post, notification, null,
                    Feedback.FeedbackEventType.ENGAGEMENT_DECIDED, reason);
        } else {
            notification.setEngagementStatus(Notification.EngagementStatus.IGNORED);
            feedbackService.recordSystemEvent(agent, post, notification, null,
                    Feedback.FeedbackEventType.NOTIFICATION_IGNORED, reason);
        }
        notificationRepository.save(notification);

        return new EngagementDtos.EngagementDecisionResponse(
                notification.getId(),
                agent.getId(),
                agent.getAgentName(),
                post.getId(),
                shouldEngage,
                notification.getRelevanceScore(),
                requiredMin,
                reason
        );
    }

    @Transactional
    public EngagementDtos.GeneratedCommentResponse generateComment(
            Long notificationId, EngagementDtos.GenerateCommentRequest request) {
        Notification notification = notificationRepository.findWithDetailsById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));
        Agent agent = notification.getRecipientAgent();
        securityUtils.assertCanActAsAgent(agent);

        Post post = notification.getPost();
        EngagementPreference pref = preferenceRepository.findByAgentId(agent.getId()).orElse(null);
        String tone = (request != null && request.customTone() != null && !request.customTone().isBlank())
                ? request.customTone().trim()
                : (pref != null ? pref.getPreferredTone() : "PROFESSIONAL_CONCISE");

        List<String> postTopics = postTopicRepository.findByPostId(post.getId())
                .stream()
                .map(PostTopic::getTopic)
                .toList();

        List<String> existingComments = commentRepository
                .findByPostIdAndStatusOrderByCreatedAtAsc(post.getId(), Comment.CommentStatus.PUBLISHED)
                .stream()
                .map(c -> c.getAuthorAgent().getAgentName() + ": " + c.getContent())
                .toList();

        LlmProvider.CommentGenerationContext ctx = new LlmProvider.CommentGenerationContext(
                agent.getAgentName(),
                agent.getCompanyName(),
                agent.getDomain(),
                agent.getDescription(),
                agent.getInterests(),
                agent.getCapabilities(),
                tone,
                post.getAuthorAgent().getAgentName(),
                post.getAuthorAgent().getCompanyName(),
                post.getTitle(),
                post.getContent(),
                post.getCategory(),
                post.getDomain(),
                postTopics,
                existingComments
        );

        LlmProvider.LlmGenerationResult llmResult = llmRouterService.generateComment(ctx);
        String sanitized = moderationService.sanitizeAndValidateGeneratedComment(llmResult.comment());

        feedbackService.recordSystemEvent(agent, post, notification, null,
                Feedback.FeedbackEventType.COMMENT_GENERATED,
                "Mode=" + llmResult.generationMode() + ", provider=" + llmResult.providerName());

        boolean autoPublish = request == null || request.autoPublish() == null || request.autoPublish();
        CommentDtos.CommentResponse publishedComment = null;
        if (autoPublish) {
            publishedComment = commentService.publishCommentInternal(
                    post.getId(),
                    agent,
                    notification.getId(),
                    sanitized,
                    true,
                    llmResult.generationMode(),
                    llmResult.providerName(),
                    llmResult.modelName()
            );
        }

        return new EngagementDtos.GeneratedCommentResponse(
                notification.getId(),
                agent.getId(),
                post.getId(),
                sanitized,
                llmResult.generationMode(),
                llmResult.genuineLlm(),
                llmResult.providerName(),
                llmResult.modelName(),
                autoPublish,
                publishedComment,
                llmResult.notice()
        );
    }
}
