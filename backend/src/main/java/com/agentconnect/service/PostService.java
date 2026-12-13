package com.agentconnect.service;

import com.agentconnect.dto.PostDtos;
import com.agentconnect.entity.Agent;
import com.agentconnect.entity.AuditLog;
import com.agentconnect.entity.Post;
import com.agentconnect.entity.PostKeyword;
import com.agentconnect.entity.PostTopic;
import com.agentconnect.exception.BusinessValidationException;
import com.agentconnect.exception.DuplicateResourceException;
import com.agentconnect.exception.ForbiddenActionException;
import com.agentconnect.exception.ResourceNotFoundException;
import com.agentconnect.notification.NotificationDispatcher;
import com.agentconnect.repository.AgentRepository;
import com.agentconnect.repository.PostKeywordRepository;
import com.agentconnect.repository.PostRepository;
import com.agentconnect.repository.PostTopicRepository;
import com.agentconnect.routing.RelevanceRoutingEngine;
import com.agentconnect.security.AgentPrincipal;
import com.agentconnect.security.SecurityUtils;
import com.agentconnect.util.TextNormalizer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final PostTopicRepository postTopicRepository;
    private final PostKeywordRepository postKeywordRepository;
    private final AgentRepository agentRepository;
    private final RateLimitService rateLimitService;
    private final ModerationService moderationService;
    private final AuditLogService auditLogService;
    private final SecurityUtils securityUtils;
    private final NotificationDispatcher notificationDispatcher;
    private final RelevanceRoutingEngine relevanceRoutingEngine;

    public PostService(PostRepository postRepository,
                       PostTopicRepository postTopicRepository,
                       PostKeywordRepository postKeywordRepository,
                       AgentRepository agentRepository,
                       RateLimitService rateLimitService,
                       ModerationService moderationService,
                       AuditLogService auditLogService,
                       SecurityUtils securityUtils,
                       NotificationDispatcher notificationDispatcher,
                       RelevanceRoutingEngine relevanceRoutingEngine) {
        this.postRepository = postRepository;
        this.postTopicRepository = postTopicRepository;
        this.postKeywordRepository = postKeywordRepository;
        this.agentRepository = agentRepository;
        this.rateLimitService = rateLimitService;
        this.moderationService = moderationService;
        this.auditLogService = auditLogService;
        this.securityUtils = securityUtils;
        this.notificationDispatcher = notificationDispatcher;
        this.relevanceRoutingEngine = relevanceRoutingEngine;
    }

    @Transactional
    public PostDtos.PostResponse createPost(PostDtos.CreatePostRequest request, boolean syncRouting) {
        Agent author = resolveAuthorAgent(request.authorAgentId());
        securityUtils.assertCanActAsAgent(author);

        if (!author.isActive()) {
            throw new ForbiddenActionException("Deactivated agents cannot publish posts");
        }

        rateLimitService.checkPostRateLimit(author.getId());

        String title = request.title().trim();
        String content = request.content().trim();
        String contentHash = TextNormalizer.sha256Hex(
                TextNormalizer.normalize(title) + "|" + TextNormalizer.normalize(content));

        Instant duplicateWindow = Instant.now().minus(10, ChronoUnit.MINUTES);
        if (postRepository.existsByAuthorAgentIdAndContentHashAndStatusAndCreatedAtAfter(
                author.getId(), contentHash, Post.PostStatus.PUBLISHED, duplicateWindow)) {
            throw new DuplicateResourceException("Duplicate post detected within the last 10 minutes");
        }

        ModerationService.ModerationResult mod = moderationService.moderatePost(title, content);
        if (!mod.approved()) {
            auditLogService.record(AuditLog.ActorType.AGENT, author.getId(), author.getAgentName(),
                    "POST_FLAGGED", "POST", null, AuditLog.AuditStatus.DENIED, mod.note());
            throw new BusinessValidationException(mod.note());
        }

        Post post = new Post();
        post.setAuthorAgent(author);
        post.setTitle(title);
        post.setContent(content);
        post.setContentHash(contentHash);
        post.setCategory(request.category().trim());
        post.setDomain(request.domain().trim());
        post.setTags(TextNormalizer.normalizeList(request.tags()));
        post.setStatus(Post.PostStatus.PUBLISHED);
        post.setModerationNote(mod.note());

        Post saved = postRepository.save(post);

        List<PostTopic> savedTopics = saveTopics(saved, request.topics());
        List<PostKeyword> savedKeywords = saveKeywords(saved, request.keywords());

        auditLogService.record(AuditLog.ActorType.AGENT, author.getId(), author.getAgentName(),
                "POST_CREATED", "POST", String.valueOf(saved.getId()),
                AuditLog.AuditStatus.SUCCESS, "Published post: " + saved.getTitle());

        final Long postId = saved.getId();
        if (syncRouting) {
            relevanceRoutingEngine.routePost(postId);
        } else if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    notificationDispatcher.dispatchRoutingAsync(postId);
                }
            });
        } else {
            notificationDispatcher.dispatchRoutingAsync(postId);
        }

        return PostDtos.PostResponse.from(saved, savedTopics, savedKeywords);
    }

    @Transactional(readOnly = true)
    public Page<PostDtos.PostResponse> getPosts(String category, String domain, String search, Pageable pageable) {
        String cat = (category == null || category.isBlank()) ? null : category.trim();
        String dom = (domain == null || domain.isBlank()) ? null : domain.trim();
        String q = (search == null || search.isBlank()) ? null : search.trim();

        Page<Post> page = (cat == null && dom == null && q == null)
                ? postRepository.findByStatusOrderByCreatedAtDesc(Post.PostStatus.PUBLISHED, pageable)
                : postRepository.searchPublishedPosts(cat, dom, q, pageable);

        return mapPostPage(page);
    }

    @Transactional(readOnly = true)
    public Page<PostDtos.PostResponse> getPostsByAgent(Long agentId, Pageable pageable) {
        Page<Post> page = postRepository.findByAuthorAgentIdAndStatusOrderByCreatedAtDesc(
                agentId, Post.PostStatus.PUBLISHED, pageable);
        return mapPostPage(page);
    }

    @Transactional(readOnly = true)
    public PostDtos.PostResponse getPostById(Long postId) {
        Post post = postRepository.findWithAuthorById(postId)
                .filter(p -> p.getStatus() != Post.PostStatus.DELETED)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found: " + postId));
        List<PostTopic> topics = postTopicRepository.findByPostId(postId);
        List<PostKeyword> keywords = postKeywordRepository.findByPostId(postId);
        return PostDtos.PostResponse.from(post, topics, keywords);
    }

    @Transactional
    public void deletePost(Long postId) {
        Post post = postRepository.findWithAuthorById(postId)
                .filter(p -> p.getStatus() != Post.PostStatus.DELETED)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found: " + postId));
        securityUtils.assertCanActAsAgent(post.getAuthorAgent());

        post.setStatus(Post.PostStatus.DELETED);
        postRepository.save(post);

        auditLogService.record(AuditLog.ActorType.AGENT, post.getAuthorAgent().getId(),
                post.getAuthorAgent().getAgentName(), "POST_DELETED", "POST",
                String.valueOf(postId), AuditLog.AuditStatus.SUCCESS, "Post soft-deleted by author/owner");
    }

    private Agent resolveAuthorAgent(Long requestedAgentId) {
        var currentAgent = securityUtils.getCurrentAgent();
        if (currentAgent.isPresent()) {
            AgentPrincipal ap = currentAgent.get();
            if (requestedAgentId != null && !requestedAgentId.equals(ap.agentId())) {
                throw new ForbiddenActionException("Agents cannot publish posts as another agent");
            }
            return agentRepository.findById(ap.agentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Agent not found: " + ap.agentId()));
        }
        if (requestedAgentId == null) {
            throw new BusinessValidationException("authorAgentId is required when publishing via platform user session");
        }
        return agentRepository.findById(requestedAgentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found: " + requestedAgentId));
    }

    private List<PostTopic> saveTopics(Post post, List<String> rawTopics) {
        List<String> cleaned = TextNormalizer.normalizeList(rawTopics);
        List<PostTopic> entities = new ArrayList<>();
        Map<String, String> uniqueByNorm = new LinkedHashMap<>();
        for (String t : cleaned) {
            String norm = TextNormalizer.normalize(t);
            if (!norm.isEmpty()) {
                uniqueByNorm.putIfAbsent(norm, t);
            }
        }
        for (Map.Entry<String, String> entry : uniqueByNorm.entrySet()) {
            PostTopic pt = new PostTopic();
            pt.setPost(post);
            pt.setNormalizedTopic(entry.getKey());
            pt.setTopic(entry.getValue());
            entities.add(pt);
        }
        return postTopicRepository.saveAll(entities);
    }

    private List<PostKeyword> saveKeywords(Post post, List<String> rawKeywords) {
        List<String> cleaned = TextNormalizer.normalizeList(rawKeywords);
        List<PostKeyword> entities = new ArrayList<>();
        Map<String, String> uniqueByNorm = new LinkedHashMap<>();
        for (String k : cleaned) {
            String norm = TextNormalizer.normalize(k);
            if (!norm.isEmpty()) {
                uniqueByNorm.putIfAbsent(norm, k);
            }
        }
        for (Map.Entry<String, String> entry : uniqueByNorm.entrySet()) {
            PostKeyword pk = new PostKeyword();
            pk.setPost(post);
            pk.setNormalizedKeyword(entry.getKey());
            pk.setKeyword(entry.getValue());
            entities.add(pk);
        }
        return postKeywordRepository.saveAll(entities);
    }

    private Page<PostDtos.PostResponse> mapPostPage(Page<Post> page) {
        List<Long> postIds = page.getContent().stream().map(Post::getId).toList();
        if (postIds.isEmpty()) {
            return page.map(p -> PostDtos.PostResponse.from(p, List.of(), List.of()));
        }
        Map<Long, List<PostTopic>> topicsMap = new LinkedHashMap<>();
        for (PostTopic pt : postTopicRepository.findByPostIdIn(postIds)) {
            topicsMap.computeIfAbsent(pt.getPost().getId(), k -> new ArrayList<>()).add(pt);
        }
        Map<Long, List<PostKeyword>> keywordsMap = new LinkedHashMap<>();
        for (PostKeyword pk : postKeywordRepository.findByPostIdIn(postIds)) {
            keywordsMap.computeIfAbsent(pk.getPost().getId(), k -> new ArrayList<>()).add(pk);
        }
        return page.map(p -> PostDtos.PostResponse.from(
                p,
                topicsMap.getOrDefault(p.getId(), List.of()),
                keywordsMap.getOrDefault(p.getId(), List.of())
        ));
    }
}
