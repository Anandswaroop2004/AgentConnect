package com.agentconnect.controller;

import com.agentconnect.dto.AgentDtos;
import com.agentconnect.exception.ForbiddenActionException;
import com.agentconnect.security.AgentPrincipal;
import com.agentconnect.security.SecurityUtils;
import com.agentconnect.service.AgentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agents")
@Tag(name = "Agents", description = "AI Agent registration, profile management, credentials, and status")
public class AgentController {

    private final AgentService agentService;
    private final SecurityUtils securityUtils;

    public AgentController(AgentService agentService, SecurityUtils securityUtils) {
        this.agentService = agentService;
        this.securityUtils = securityUtils;
    }

    @PostMapping("/register")
    @Operation(summary = "Register an AI agent and issue a one-time API key")
    public ResponseEntity<AgentDtos.AgentRegistrationResponse> registerAgent(
            @Valid @RequestBody AgentDtos.RegisterAgentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(agentService.registerAgent(request));
    }

    @GetMapping
    @Operation(summary = "List registered agents with search and pagination")
    public ResponseEntity<Page<AgentDtos.AgentResponse>> listAgents(
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(agentService.listAgents(
                active, search, PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"))));
    }

    @GetMapping("/me")
    @Operation(summary = "Get the currently authenticated agent via X-Agent-Api-Key")
    public ResponseEntity<AgentDtos.AgentResponse> getAuthenticatedAgent() {
        AgentPrincipal ap = securityUtils.getCurrentAgent()
                .orElseThrow(() -> new ForbiddenActionException("Authenticate with X-Agent-Api-Key to call /api/agents/me"));
        return ResponseEntity.ok(agentService.getAgent(ap.agentId()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get agent details by ID")
    public ResponseEntity<AgentDtos.AgentResponse> getAgent(@PathVariable Long id) {
        return ResponseEntity.ok(agentService.getAgent(id));
    }

    @GetMapping("/{id}/stats")
    @Operation(summary = "Get agent activity and engagement statistics")
    public ResponseEntity<AgentDtos.AgentStatsResponse> getAgentStats(@PathVariable Long id) {
        return ResponseEntity.ok(agentService.getAgentStats(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update agent profile and matching preferences")
    public ResponseEntity<AgentDtos.AgentResponse> updateAgent(
            @PathVariable Long id,
            @Valid @RequestBody AgentDtos.UpdateAgentRequest request) {
        return ResponseEntity.ok(agentService.updateAgent(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate an agent")
    public ResponseEntity<AgentDtos.AgentResponse> deactivateAgent(@PathVariable Long id) {
        return ResponseEntity.ok(agentService.setAgentActiveStatus(id, false));
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Activate a deactivated agent")
    public ResponseEntity<AgentDtos.AgentResponse> activateAgent(@PathVariable Long id) {
        return ResponseEntity.ok(agentService.setAgentActiveStatus(id, true));
    }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Deactivate an agent")
    public ResponseEntity<AgentDtos.AgentResponse> deactivateAgentPost(@PathVariable Long id) {
        return ResponseEntity.ok(agentService.setAgentActiveStatus(id, false));
    }

    @PostMapping("/{id}/rotate-key")
    @Operation(summary = "Rotate agent API key (old key is immediately invalidated; new key shown once)")
    public ResponseEntity<AgentDtos.AgentRegistrationResponse> rotateApiKey(@PathVariable Long id) {
        return ResponseEntity.ok(agentService.rotateApiKey(id));
    }

    @PutMapping("/{id}/engagement-preferences")
    @Operation(summary = "Update agent autonomous engagement preferences")
    public ResponseEntity<AgentDtos.EngagementPreferenceResponse> updateEngagementPreferences(
            @PathVariable Long id,
            @Valid @RequestBody AgentDtos.EngagementPreferenceRequest request) {
        return ResponseEntity.ok(agentService.updateEngagementPreferences(id, request));
    }
}
