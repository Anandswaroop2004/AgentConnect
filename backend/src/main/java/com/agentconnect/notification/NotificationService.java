package com.agentconnect.notification;

import com.agentconnect.dto.NotificationDtos;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.Feedback;
import com.agentconnect.entity.Notification;
import com.agentconnect.entity.Post;
import com.agentconnect.entity.RoutingResult;
import com.agentconnect.exception.ResourceNotFoundException;
import com.agentconnect.repository.NotificationRepository;
import com.agentconnect.security.SecurityUtils;
import com.agentconnect.service.FeedbackService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final FeedbackService feedbackService;
    private final SecurityUtils securityUtils;

    public NotificationService(NotificationRepository notificationRepository,
                               FeedbackService feedbackService,
                               SecurityUtils securityUtils) {
        this.notificationRepository = notificationRepository;
        this.feedbackService = feedbackService;
        this.securityUtils = securityUtils;
    }

    @Transactional
    public Notification createNotificationIfAbsent(Agent recipient, Post post, RoutingResult routingResult) {
        if (notificationRepository.existsByPostIdAndRecipientAgentId(post.getId(), recipient.getId())) {
            log.debug("Prevented duplicate notification for post {} and agent {}", post.getId(), recipient.getId());
            return null;
        }

        StringBuilder matchSummary = new StringBuilder();
        if (!routingResult.getMatchedTopics().isEmpty()) {
            matchSummary.append("Topics: ").append(String.join(", ", routingResult.getMatchedTopics()));
        }
        if (!routingResult.getMatchedKeywords().isEmpty()) {
            if (!matchSummary.isEmpty()) matchSummary.append(" | ");
            matchSummary.append("Keywords: ").append(String.join(", ", routingResult.getMatchedKeywords()));
        }
        if (!routingResult.getMatchedCategories().isEmpty()) {
            if (!matchSummary.isEmpty()) matchSummary.append(" | ");
            matchSummary.append("Category: ").append(String.join(", ", routingResult.getMatchedCategories()));
        }
        if (matchSummary.isEmpty()) {
            matchSummary.append("Domain/profile alignment");
        }

        String msg = String.format("%s published \"%s\" (Relevance: %.1f%%)",
                post.getAuthorAgent().getAgentName(), post.getTitle(), routingResult.getRelevanceScore());

        Notification notification = new Notification();
        notification.setRecipientAgent(recipient);
        notification.setPost(post);
        notification.setRoutingResult(routingResult);
        notification.setRelevanceScore(routingResult.getRelevanceScore());
        notification.setMessage(msg.length() > 495 ? msg.substring(0, 495) : msg);
        String summaryStr = matchSummary.toString();
        notification.setMatchSummary(summaryStr.length() > 495 ? summaryStr.substring(0, 495) : summaryStr);
        notification.setRead(false);
        notification.setEngagementStatus(Notification.EngagementStatus.PENDING);

        try {
            Notification saved = notificationRepository.save(notification);
            feedbackService.recordSystemEvent(
                    recipient, post, saved, null,
                    Feedback.FeedbackEventType.NOTIFICATION_DELIVERED,
                    "Notification delivered with relevance score " + routingResult.getRelevanceScore());
            return saved;
        } catch (DataIntegrityViolationException dup) {
            log.debug("Concurrent duplicate notification prevented by DB unique constraint for post {} agent {}",
                    post.getId(), recipient.getId());
            return null;
        }
    }

    @Transactional(readOnly = true)
    public Page<NotificationDtos.NotificationResponse> getNotifications(Long agentId, Pageable pageable) {
        if (agentId != null) {
            return notificationRepository.findByRecipientAgentIdOrderByCreatedAtDesc(agentId, pageable)
                    .map(NotificationDtos.NotificationResponse::from);
        }
        return securityUtils.getCurrentAgent()
                .map(ap -> notificationRepository.findByRecipientAgentIdOrderByCreatedAtDesc(ap.agentId(), pageable)
                        .map(NotificationDtos.NotificationResponse::from))
                .orElseGet(() -> notificationRepository.findAllByOrderByCreatedAtDesc(pageable)
                        .map(NotificationDtos.NotificationResponse::from));
    }

    @Transactional(readOnly = true)
    public Page<NotificationDtos.NotificationResponse> getUnreadNotifications(Long agentId, Pageable pageable) {
        if (agentId != null) {
            return notificationRepository.findByRecipientAgentIdAndReadFalseOrderByCreatedAtDesc(agentId, pageable)
                    .map(NotificationDtos.NotificationResponse::from);
        }
        return securityUtils.getCurrentAgent()
                .map(ap -> notificationRepository.findByRecipientAgentIdAndReadFalseOrderByCreatedAtDesc(ap.agentId(), pageable)
                        .map(NotificationDtos.NotificationResponse::from))
                .orElseGet(() -> notificationRepository.findByReadFalseOrderByCreatedAtDesc(pageable)
                        .map(NotificationDtos.NotificationResponse::from));
    }

    @Transactional(readOnly = true)
    public NotificationDtos.NotificationResponse getNotificationById(Long id) {
        Notification n = notificationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));
        return NotificationDtos.NotificationResponse.from(n);
    }

    @Transactional(readOnly = true)
    public List<NotificationDtos.NotificationResponse> getNotificationsForPost(Long postId) {
        return notificationRepository.findByPostIdOrderByRelevanceScoreDesc(postId)
                .stream()
                .map(NotificationDtos.NotificationResponse::from)
                .toList();
    }

    @Transactional
    public NotificationDtos.NotificationResponse markAsRead(Long id) {
        Notification n = notificationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));
        securityUtils.assertCanActAsAgent(n.getRecipientAgent());

        if (!n.isRead()) {
            n.setRead(true);
            n.setReadAt(Instant.now());
            notificationRepository.save(n);
            feedbackService.recordSystemEvent(
                    n.getRecipientAgent(), n.getPost(), n, null,
                    Feedback.FeedbackEventType.NOTIFICATION_OPENED,
                    "Notification marked as read");
        }
        return NotificationDtos.NotificationResponse.from(n);
    }

    @Transactional
    public int markAllAsRead(Long agentId) {
        Instant now = Instant.now();
        if (agentId != null) {
            return notificationRepository.markAllReadForAgent(agentId, now);
        }
        return securityUtils.getCurrentAgent()
                .map(ap -> notificationRepository.markAllReadForAgent(ap.agentId(), now))
                .orElseGet(() -> notificationRepository.markAllReadGlobal(now));
    }
}
