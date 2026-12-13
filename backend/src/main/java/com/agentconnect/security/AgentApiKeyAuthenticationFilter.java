package com.agentconnect.security;

import com.agentconnect.entity.Agent;
import com.agentconnect.repository.AgentRepository;
import com.agentconnect.util.TextNormalizer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Optional;

@Component
public class AgentApiKeyAuthenticationFilter extends OncePerRequestFilter {

    public static final String HEADER_AGENT_API_KEY = "X-Agent-Api-Key";

    private final AgentRepository agentRepository;

    public AgentApiKeyAuthenticationFilter(AgentRepository agentRepository) {
        this.agentRepository = agentRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String apiKey = request.getHeader(HEADER_AGENT_API_KEY);
        if (apiKey != null && !apiKey.isBlank()) {
            String keyHash = TextNormalizer.sha256Hex(apiKey.trim());
            Optional<Agent> agentOpt = agentRepository.findByApiKeyHash(keyHash);
            if (agentOpt.isPresent()) {
                Agent agent = agentOpt.get();
                boolean constantTimeMatch = MessageDigest.isEqual(
                        keyHash.getBytes(StandardCharsets.UTF_8),
                        agent.getApiKeyHash().getBytes(StandardCharsets.UTF_8)
                );
                if (constantTimeMatch && agent.isActive()) {
                    AgentPrincipal principal = new AgentPrincipal(
                            agent.getId(),
                            agent.getAgentName(),
                            agent.getCompanyName(),
                            agent.isActive()
                    );
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                            principal,
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_AGENT"))
                    );
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
