package com.agentconnect.controller;

import com.agentconnect.ai.LlmRouterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
@Tag(name = "Health", description = "Service health check")
public class HealthController {

    private final LlmRouterService llmRouterService;

    public HealthController(LlmRouterService llmRouterService) {
        this.llmRouterService = llmRouterService;
    }

    @GetMapping
    @Operation(summary = "Check API health and AI provider status")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "AgentConnect",
                "timestamp", Instant.now(),
                "ai", llmRouterService.getAiStatus()
        ));
    }
}
