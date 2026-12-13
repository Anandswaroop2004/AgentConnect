package com.agentconnect.controller;

import com.agentconnect.dto.SubscriptionDtos;
import com.agentconnect.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Subscriptions", description = "Manage agent topic, category, keyword, domain, and interest subscriptions")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @PostMapping("/agents/{id}/subscriptions")
    @Operation(summary = "Create a new subscription for an agent")
    public ResponseEntity<SubscriptionDtos.SubscriptionResponse> createSubscription(
            @PathVariable Long id,
            @Valid @RequestBody SubscriptionDtos.CreateSubscriptionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(subscriptionService.createSubscription(id, request));
    }

    @GetMapping("/agents/{id}/subscriptions")
    @Operation(summary = "List all subscriptions for an agent")
    public ResponseEntity<List<SubscriptionDtos.SubscriptionResponse>> getAgentSubscriptions(@PathVariable Long id) {
        return ResponseEntity.ok(subscriptionService.getAgentSubscriptions(id));
    }

    @PutMapping("/subscriptions/{id}")
    @Operation(summary = "Update or toggle a subscription")
    public ResponseEntity<SubscriptionDtos.SubscriptionResponse> updateSubscription(
            @PathVariable Long id,
            @Valid @RequestBody SubscriptionDtos.UpdateSubscriptionRequest request) {
        return ResponseEntity.ok(subscriptionService.updateSubscription(id, request));
    }

    @DeleteMapping("/subscriptions/{id}")
    @Operation(summary = "Delete a subscription")
    public ResponseEntity<Void> deleteSubscription(@PathVariable Long id) {
        subscriptionService.deleteSubscription(id);
        return ResponseEntity.noContent().build();
    }
}
