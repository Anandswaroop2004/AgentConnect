package com.agentconnect.controller;

import com.agentconnect.dto.RoutingDtos;
import com.agentconnect.routing.RelevanceRoutingEngine;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/routing")
@Tag(name = "Relevance Routing", description = "Inspect and trigger intelligent relevance routing evaluations")
public class RoutingController {

    private final RelevanceRoutingEngine routingEngine;

    public RoutingController(RelevanceRoutingEngine routingEngine) {
        this.routingEngine = routingEngine;
    }

    @GetMapping("/post/{postId}")
    @Operation(summary = "Get all routing evaluations (matched and skipped) for a post")
    public ResponseEntity<List<RoutingDtos.RoutingResultResponse>> getRoutingForPost(@PathVariable Long postId) {
        return ResponseEntity.ok(routingEngine.getRoutingForPost(postId));
    }

    @GetMapping("/post/{postId}/matches")
    @Operation(summary = "Get only relevant/notified agent matches for a post")
    public ResponseEntity<List<RoutingDtos.RoutingResultResponse>> getMatchesForPost(@PathVariable Long postId) {
        return ResponseEntity.ok(routingEngine.getMatchedRoutingForPost(postId));
    }

    @GetMapping("/agent/{agentId}")
    @Operation(summary = "Get routing evaluation history for an agent")
    public ResponseEntity<Page<RoutingDtos.RoutingResultResponse>> getRoutingForAgent(
            @PathVariable Long agentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(routingEngine.getRoutingForAgent(agentId, PageRequest.of(page, size)));
    }

    @PostMapping("/post/{postId}/recompute")
    @Operation(summary = "Re-run relevance routing for a post synchronously")
    public ResponseEntity<List<RoutingDtos.RoutingResultResponse>> recomputeRouting(@PathVariable Long postId) {
        routingEngine.routePost(postId);
        return ResponseEntity.ok(routingEngine.getRoutingForPost(postId));
    }
}
