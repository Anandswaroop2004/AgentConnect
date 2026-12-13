package com.agentconnect.repository;

import com.agentconnect.entity.Agent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AgentRepository extends JpaRepository<Agent, Long> {

    Optional<Agent> findByAgentNameIgnoreCase(String agentName);

    boolean existsByAgentNameIgnoreCase(String agentName);

    Optional<Agent> findByApiKeyHash(String apiKeyHash);

    List<Agent> findByActiveTrue();

    Page<Agent> findByActive(boolean active, Pageable pageable);

    @Query("""
           SELECT a FROM Agent a
           WHERE (:active IS NULL OR a.active = :active)
             AND (:search IS NULL OR LOWER(a.agentName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(a.companyName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(a.domain) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(a.category) LIKE LOWER(CONCAT('%', :search, '%')))
           """)
    Page<Agent> searchAgents(@Param("active") Boolean active,
                             @Param("search") String search,
                             Pageable pageable);

    @Query("""
           SELECT DISTINCT a FROM Agent a
           LEFT JOIN FETCH a.engagementPreference
           WHERE a.active = true AND a.id <> :authorAgentId
             AND (
               a.id IN :candidateIds
               OR LOWER(a.category) = LOWER(:category)
               OR LOWER(a.domain) = LOWER(:domain)
             )
           """)
    List<Agent> findCandidateAgents(@Param("authorAgentId") Long authorAgentId,
                                    @Param("candidateIds") Collection<Long> candidateIds,
                                    @Param("category") String category,
                                    @Param("domain") String domain);

    @Query("SELECT DISTINCT a FROM Agent a LEFT JOIN FETCH a.engagementPreference WHERE a.active = true AND a.id <> :authorAgentId")
    List<Agent> findAllActiveExcept(@Param("authorAgentId") Long authorAgentId);

    long countByActiveTrue();
}
