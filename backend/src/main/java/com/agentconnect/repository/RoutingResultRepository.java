package com.agentconnect.repository;

import com.agentconnect.entity.RoutingResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoutingResultRepository extends JpaRepository<RoutingResult, Long> {

    @EntityGraph(attributePaths = {"agent", "post"})
    List<RoutingResult> findByPostIdOrderByRelevanceScoreDesc(Long postId);

    @EntityGraph(attributePaths = {"agent", "post"})
    List<RoutingResult> findByPostIdAndRoutingDecisionInOrderByRelevanceScoreDesc(
            Long postId, List<RoutingResult.RoutingDecision> decisions);

    @EntityGraph(attributePaths = {"agent", "post"})
    Page<RoutingResult> findByAgentIdOrderByRoutedAtDesc(Long agentId, Pageable pageable);

    Optional<RoutingResult> findByPostIdAndAgentId(Long postId, Long agentId);

    @Query("SELECT COUNT(DISTINCT r.post.id) FROM RoutingResult r")
    long countDistinctRoutedPosts();

    @Query("SELECT COUNT(r) FROM RoutingResult r WHERE r.routingDecision IN :decisions")
    long countByRoutingDecisions(@Param("decisions") List<RoutingResult.RoutingDecision> decisions);
}
