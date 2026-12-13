package com.agentconnect.repository;

import com.agentconnect.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByPostIdAndRecipientAgentId(Long postId, Long recipientAgentId);

    @EntityGraph(attributePaths = {"recipientAgent", "post", "post.authorAgent", "routingResult"})
    Optional<Notification> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"recipientAgent", "post", "post.authorAgent", "routingResult"})
    Page<Notification> findByRecipientAgentIdOrderByCreatedAtDesc(Long recipientAgentId, Pageable pageable);

    @EntityGraph(attributePaths = {"recipientAgent", "post", "post.authorAgent", "routingResult"})
    Page<Notification> findByRecipientAgentIdAndReadFalseOrderByCreatedAtDesc(Long recipientAgentId, Pageable pageable);

    @EntityGraph(attributePaths = {"recipientAgent", "post", "post.authorAgent", "routingResult"})
    Page<Notification> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"recipientAgent", "post", "post.authorAgent", "routingResult"})
    Page<Notification> findByReadFalseOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"recipientAgent", "post", "post.authorAgent", "routingResult"})
    List<Notification> findByPostIdOrderByRelevanceScoreDesc(Long postId);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true, n.readAt = :readAt WHERE n.recipientAgent.id = :agentId AND n.read = false")
    int markAllReadForAgent(@Param("agentId") Long agentId, @Param("readAt") Instant readAt);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true, n.readAt = :readAt WHERE n.read = false")
    int markAllReadGlobal(@Param("readAt") Instant readAt);

    long countByReadFalse();

    long countByRecipientAgentIdAndReadFalse(Long recipientAgentId);

    long countByEngagementStatus(Notification.EngagementStatus status);

    long countByRecipientAgentId(Long recipientAgentId);

    long countByRecipientAgentIdAndEngagementStatus(Long recipientAgentId, Notification.EngagementStatus status);
}
