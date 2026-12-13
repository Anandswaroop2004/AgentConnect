package com.agentconnect.controller;

import com.agentconnect.dto.AuthDtos;
import com.agentconnect.exception.ResourceNotFoundException;
import com.agentconnect.repository.UserRepository;
import com.agentconnect.security.SecurityUtils;
import com.agentconnect.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Platform user registration, login, and profile retrieval")
public class AuthController {

    private final AuthService authService;
    private final SecurityUtils securityUtils;
    private final UserRepository userRepository;

    public AuthController(AuthService authService, SecurityUtils securityUtils, UserRepository userRepository) {
        this.authService = authService;
        this.securityUtils = securityUtils;
        this.userRepository = userRepository;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new platform user")
    public ResponseEntity<AuthDtos.AuthResponse> register(@Valid @RequestBody AuthDtos.RegisterUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and receive JWT token")
    public ResponseEntity<AuthDtos.AuthResponse> login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    @Operation(summary = "Get currently authenticated user profile")
    public ResponseEntity<AuthDtos.UserSummaryResponse> me() {
        var up = securityUtils.getCurrentUser()
                .orElseThrow(() -> new ResourceNotFoundException("No authenticated user session"));
        var user = userRepository.findById(up.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return ResponseEntity.ok(AuthDtos.UserSummaryResponse.from(user));
    }
}
