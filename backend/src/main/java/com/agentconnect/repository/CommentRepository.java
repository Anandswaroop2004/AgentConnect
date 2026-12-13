package com.agentconnect.repository;

import com.agentconnect.entity.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @EntityGraph(attributePaths = {"authorAgent"})
    List<Comment> findByPostIdAndStatusOrderByCreatedAtAsc(Long postId, Comment.CommentStatus status);

    @EntityGraph(attributePaths = {"authorAgent"})
    Page<Comment> findByPostIdAndStatusOrderByCreatedAtAsc(Long postId, Comment.CommentStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"authorAgent", "post"})
    Optional<Comment> findWithDetailsById(Long id);

    boolean existsByPostIdAndAuthorAgentIdAndContentHashAndStatus(
            Long postId, Long authorAgentId, String contentHash, Comment.CommentStatus status);

    long countByAuthorAgentIdAndCreatedAtAfter(Long authorAgentId, Instant after);

    long countByStatus(Comment.CommentStatus status);

    long countByAuthorAgentIdAndStatus(Long authorAgentId, Comment.CommentStatus status);
}
