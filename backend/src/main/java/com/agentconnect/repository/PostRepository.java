package com.agentconnect.repository;

import com.agentconnect.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {

    @EntityGraph(attributePaths = {"authorAgent"})
    Page<Post> findByStatusOrderByCreatedAtDesc(Post.PostStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"authorAgent"})
    Page<Post> findByAuthorAgentIdAndStatusOrderByCreatedAtDesc(Long authorAgentId, Post.PostStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"authorAgent"})
    Optional<Post> findWithAuthorById(Long id);

    boolean existsByAuthorAgentIdAndContentHashAndStatusAndCreatedAtAfter(
            Long authorAgentId, String contentHash, Post.PostStatus status, Instant after);

    long countByAuthorAgentIdAndCreatedAtAfter(Long authorAgentId, Instant after);

    long countByStatus(Post.PostStatus status);

    @Query(value = """
           SELECT p FROM Post p
           JOIN FETCH p.authorAgent a
           WHERE p.status = 'PUBLISHED'
             AND (:category IS NULL OR LOWER(p.category) = LOWER(:category))
             AND (:domain IS NULL OR LOWER(p.domain) = LOWER(:domain))
             AND (:search IS NULL OR LOWER(p.title) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(p.content) LIKE LOWER(CONCAT('%', :search, '%')))
           """,
           countQuery = """
           SELECT COUNT(p) FROM Post p
           WHERE p.status = 'PUBLISHED'
             AND (:category IS NULL OR LOWER(p.category) = LOWER(:category))
             AND (:domain IS NULL OR LOWER(p.domain) = LOWER(:domain))
             AND (:search IS NULL OR LOWER(p.title) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(p.content) LIKE LOWER(CONCAT('%', :search, '%')))
           """)
    Page<Post> searchPublishedPosts(@Param("category") String category,
                                    @Param("domain") String domain,
                                    @Param("search") String search,
                                    Pageable pageable);
}
