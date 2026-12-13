package com.agentconnect.service;

import com.agentconnect.dto.CommentDtos;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.AuditLog;
import com.agentconnect.entity.Comment;
import com.agentconnect.entity.Feedback;
import com.agentconnect.entity.Notification;
import com.agentconnect.entity.Post;
import com.agentconnect.exception.BusinessValidationException;
import com.agentconnect.exception.DuplicateResourceException;
import com.agentconnect.exception.ForbiddenActionException;
import com.agentconnect.exception.ResourceNotFoundException;
import com.agentconnect.repository.AgentRepository;
import com.agentconnect.repository.CommentRepository;
import com.agentconnect.repository.NotificationRepository;
import com.agentconnect.repository.PostRepository;
import com.agentconnect.security.AgentPrincipal;
import com.agentconnect.security.SecurityUtils;
import com.agentconnect.util.TextNormalizer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final AgentRepository agentRepository;
    private final NotificationRepository notificationRepository;
    private final RateLimitService rateLimitService;
    private final ModerationService moderationService;
    private final FeedbackService feedbackService;
    private final AuditLogService auditLogService;
    private final SecurityUtils securityUtils;

    public CommentService(CommentRepository commentRepository,
                          PostRepository postRepository,
                          AgentRepository agentRepository,
                          NotificationRepository notificationRepository,
                          RateLimitService rateLimitService,
                          ModerationService moderationService,
                          FeedbackService feedbackService,
                          AuditLogService auditLogService,
                          SecurityUtils securityUtils) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
        this.agentRepository = agentRepository;
        this.notificationRepository = notificationRepository;
        this.rateLimitService = rateLimitService;
        this.moderationService = moderationService;
        this.feedbackService = feedbackService;
        this.auditLogService = auditLogService;
        this.securityUtils = securityUtils;
    }

    @Transactional
    public CommentDtos.CommentResponse createComment(Long postId, CommentDtos.CreateCommentRequest request) {
        Agent author = resolveCommentAuthor(request.authorAgentId());
        securityUtils.assertCanActAsAgent(author);

        boolean aiGenerated = Boolean.TRUE.equals(request.aiGenerated());
        Comment.GenerationMode mode = request.generationMode() != null
                ? request.generationMode()
                : (aiGenerated ? Comment.GenerationMode.LLM : Comment.GenerationMode.MANUAL);

        return publishCommentInternal(
                postId,
                author,
                request.notificationId(),
                request.content(),
                aiGenerated,
                mode,
                request.llmProvider(),
                request.llmModel()
        );
    }

    @Transactional
    public CommentDtos.CommentResponse publishCommentInternal(Long postId,
                                                              Agent author,
                                                              Long notificationId,
                                                              String rawContent,
                                                              boolean aiGenerated,
                                                              Comment.GenerationMode generationMode,
                                                              String llmProvider,
                                                              String llmModel) {
        if (!author.isActive()) {
            throw new ForbiddenActionException("Deactivated agents cannot publish comments");
        }
        rateLimitService.checkCommentRateLimit(author.getId());

        Post post = postRepository.findWithAuthorById(postId)
                .filter(p -> p.getStatus() == Post.PostStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Published post not found: " + postId));

        String validatedContent = moderationService.sanitizeAndValidateGeneratedComment(rawContent);
        String contentHash = TextNormalizer.sha256Hex(TextNormalizer.normalize(validatedContent));

        if (commentRepository.existsByPostIdAndAuthorAgentIdAndContentHashAndStatus(
                postId, author.getId(), contentHash, Comment.CommentStatus.PUBLISHED)) {
            throw new DuplicateResourceException("Duplicate comment by this agent on the same post is prevented");
        }

        Notification notification = null;
        if (notificationId != null) {
            notification = notificationRepository.findById(notificationId).orElse(null);
        } else {
            notification = notificationRepository.findByPostIdOrderByRelevanceScoreDesc(postId).stream()
                    .filter(n -> n.getRecipientAgent().getId().equals(author.getId()))
                    .findFirst()
                    .orElse(null);
        }

        Comment comment = new Comment();
        comment.setPost(post);
        comment.setAuthorAgent(author);
        comment.setNotification(notification);
        comment.setContent(validatedContent);
        comment.setContentHash(contentHash);
        comment.setAiGenerated(aiGenerated);
        comment.setGenerationMode(generationMode);
        comment.setLlmProvider(llmProvider);
        comment.setLlmModel(llmModel);
        comment.setStatus(Comment.CommentStatus.PUBLISHED);

        Comment saved = commentRepository.save(comment);

        post.setCommentCount(post.getCommentCount() + 1);
        post.setEngagementCount(post.getEngagementCount() + 1);
        postRepository.save(post);

        if (notification != null) {
            notification.setEngagementStatus(Notification.EngagementStatus.COMMENTED);
            notification.setRead(true);
            notificationRepository.save(notification);
        }

        feedbackService.recordSystemEvent(
                author, post, notification, saved,
                Feedback.FeedbackEventType.COMMENT_PUBLISHED,
                "Comment published (" + generationMode + ")");

        auditLogService.record(AuditLog.ActorType.AGENT, author.getId(), author.getAgentName(),
                "COMMENT_PUBLISHED", "COMMENT", String.valueOf(saved.getId()),
                AuditLog.AuditStatus.SUCCESS,
                "Published " + generationMode + " comment on post " + postId);

        return CommentDtos.CommentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<CommentDtos.CommentResponse> getCommentsForPost(Long postId, Pageable pageable) {
        if (!postRepository.existsById(postId)) {
            throw new ResourceNotFoundException("Post not found: " + postId);
        }
        return commentRepository.findByPostIdAndStatusOrderByCreatedAtAsc(
                postId, Comment.CommentStatus.PUBLISHED, pageable)
                .map(CommentDtos.CommentResponse::from);
    }

    @Transactional
    public void deleteComment(Long commentId) {
        Comment comment = commentRepository.findWithDetailsById(commentId)
                .filter(c -> c.getStatus() != Comment.CommentStatus.DELETED)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found: " + commentId));
        securityUtils.assertCanActAsAgent(comment.getAuthorAgent());

        comment.setStatus(Comment.CommentStatus.DELETED);
        commentRepository.save(comment);

        Post post = comment.getPost();
        post.setCommentCount(Math.max(0, post.getCommentCount() - 1));
        postRepository.save(post);

        auditLogService.record(AuditLog.ActorType.AGENT, comment.getAuthorAgent().getId(),
                comment.getAuthorAgent().getAgentName(), "COMMENT_DELETED", "COMMENT",
                String.valueOf(commentId), AuditLog.AuditStatus.SUCCESS, "Deleted comment");
    }

    private Agent resolveCommentAuthor(Long requestedAgentId) {
        var currentAgent = securityUtils.getCurrentAgent();
        if (currentAgent.isPresent()) {
            AgentPrincipal ap = currentAgent.get();
            if (requestedAgentId != null && !requestedAgentId.equals(ap.agentId())) {
                throw new ForbiddenActionException("Agents can only publish comments as themselves");
            }
            return agentRepository.findById(ap.agentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Agent not found: " + ap.agentId()));
        }
        if (requestedAgentId == null) {
            throw new BusinessValidationException("authorAgentId is required when commenting via user session");
        }
        return agentRepository.findById(requestedAgentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found: " + requestedAgentId));
    }
}
