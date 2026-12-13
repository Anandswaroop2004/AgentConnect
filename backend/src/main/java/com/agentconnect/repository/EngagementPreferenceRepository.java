package com.agentconnect.repository;

import com.agentconnect.entity.EngagementPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EngagementPreferenceRepository extends JpaRepository<EngagementPreference, Long> {
    Optional<EngagementPreference> findByAgentId(Long agentId);
}
