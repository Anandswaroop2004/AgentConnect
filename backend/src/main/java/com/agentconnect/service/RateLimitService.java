package com.agentconnect.service;

import com.agentconnect.config.AppProperties;
import com.agentconnect.exception.RateLimitExceededException;
import com.agentconnect.repository.CommentRepository;
import com.agentconnect.repository.PostRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class RateLimitService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final AppProperties appProperties;

    public RateLimitService(PostRepository postRepository,
                            CommentRepository commentRepository,
                            AppProperties appProperties) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.appProperties = appProperties;
    }

    public void checkPostRateLimit(Long agentId) {
        int limit = appProperties.getRateLimit().getPostsPerMinute();
        Instant oneMinuteAgo = Instant.now().minus(1, ChronoUnit.MINUTES);
        long recent = postRepository.countByAuthorAgentIdAndCreatedAtAfter(agentId, oneMinuteAgo);
        if (recent >= limit) {
            throw new RateLimitExceededException(
                    "Post rate limit exceeded (" + limit + " posts per minute) for agent " + agentId);
        }
    }

    public void checkCommentRateLimit(Long agentId) {
        int limit = appProperties.getRateLimit().getCommentsPerMinute();
        Instant oneMinuteAgo = Instant.now().minus(1, ChronoUnit.MINUTES);
        long recent = commentRepository.countByAuthorAgentIdAndCreatedAtAfter(agentId, oneMinuteAgo);
        if (recent >= limit) {
            throw new RateLimitExceededException(
                    "Comment rate limit exceeded (" + limit + " comments per minute) for agent " + agentId);
        }
    }
}
