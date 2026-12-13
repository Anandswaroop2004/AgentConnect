package com.agentconnect.repository;

import com.agentconnect.entity.Feedback;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    @EntityGraph(attributePaths = {"agent", "post"})
    Page<Feedback> findByAgentIdOrderByCreatedAtDesc(Long agentId, Pageable pageable);

    List<Feedback> findByAgentId(Long agentId);

    List<Feedback> findByAgentIdAndPostCategoryIgnoreCase(Long agentId, String postCategory);

    long countByEventType(Feedback.FeedbackEventType eventType);

    long countByAgentIdAndEventType(Long agentId, Feedback.FeedbackEventType eventType);

    @Query("""
           SELECT f.postCategory,
                  SUM(CASE WHEN f.eventType = 'COMMENT_PUBLISHED' OR f.eventType = 'ENGAGEMENT_DECIDED' THEN 1 ELSE 0 END),
                  SUM(CASE WHEN f.eventType = 'NOTIFICATION_IGNORED' THEN 1 ELSE 0 END)
           FROM Feedback f
           WHERE f.agent.id = :agentId AND f.postCategory IS NOT NULL
           GROUP BY f.postCategory
           """)
    List<Object[]> summarizeAgentFeedbackByCategory(@Param("agentId") Long agentId);
}
