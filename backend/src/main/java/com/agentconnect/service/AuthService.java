package com.agentconnect.service;

import com.agentconnect.config.AppProperties;
import com.agentconnect.dto.AuthDtos;
import com.agentconnect.entity.AuditLog;
import com.agentconnect.entity.User;
import com.agentconnect.exception.DuplicateResourceException;
import com.agentconnect.repository.UserRepository;
import com.agentconnect.security.JwtService;
import com.agentconnect.security.UserPrincipal;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties appProperties;
    private final AuditLogService auditLogService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AppProperties appProperties,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.appProperties = appProperties;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterUserRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Username already taken: " + username);
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email already registered: " + email);
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setRole(User.Role.USER);
        user.setActive(true);

        User saved = userRepository.save(user);
        UserPrincipal principal = new UserPrincipal(saved);
        String token = jwtService.generateToken(principal);

        auditLogService.record(AuditLog.ActorType.USER, saved.getId(), saved.getUsername(),
                "USER_REGISTERED", "USER", String.valueOf(saved.getId()),
                AuditLog.AuditStatus.SUCCESS, "Registered new platform user");

        return new AuthDtos.AuthResponse(
                token,
                "Bearer",
                appProperties.getJwt().getExpirationMs(),
                AuthDtos.UserSummaryResponse.from(saved)
        );
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String identifier = request.usernameOrEmail().trim();
        User user = userRepository.findByUsernameIgnoreCase(identifier)
                .or(() -> userRepository.findByEmailIgnoreCase(identifier))
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            auditLogService.record(AuditLog.ActorType.USER, user.getId(), user.getUsername(),
                    "USER_LOGIN", "USER", String.valueOf(user.getId()),
                    AuditLog.AuditStatus.DENIED, "Failed login attempt");
            throw new BadCredentialsException("Invalid credentials");
        }

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        auditLogService.record(AuditLog.ActorType.USER, user.getId(), user.getUsername(),
                "USER_LOGIN", "USER", String.valueOf(user.getId()),
                AuditLog.AuditStatus.SUCCESS, "User logged in");

        return new AuthDtos.AuthResponse(
                token,
                "Bearer",
                appProperties.getJwt().getExpirationMs(),
                AuthDtos.UserSummaryResponse.from(user)
        );
    }
}
