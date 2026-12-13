package com.agentconnect.security;

import com.agentconnect.entity.Agent;
import com.agentconnect.entity.User;
import com.agentconnect.exception.ForbiddenActionException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class SecurityUtils {

    public Optional<UserPrincipal> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal up) {
            return Optional.of(up);
        }
        return Optional.empty();
    }

    public Optional<AgentPrincipal> getCurrentAgent() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AgentPrincipal ap) {
            return Optional.of(ap);
        }
        return Optional.empty();
    }

    public void assertCanActAsAgent(Agent targetAgent) {
        Optional<AgentPrincipal> agentOpt = getCurrentAgent();
        if (agentOpt.isPresent()) {
            if (!agentOpt.get().agentId().equals(targetAgent.getId())) {
                throw new ForbiddenActionException("Agents may only perform actions on their own behalf");
            }
            if (!targetAgent.isActive()) {
                throw new ForbiddenActionException("Agent is deactivated");
            }
            return;
        }

        Optional<UserPrincipal> userOpt = getCurrentUser();
        if (userOpt.isPresent()) {
            UserPrincipal user = userOpt.get();
            if (user.getRole() == User.Role.ADMIN) {
                return;
            }
            if (targetAgent.getOwnerUser() != null && targetAgent.getOwnerUser().getId().equals(user.getId())) {
                return;
            }
            throw new ForbiddenActionException("You do not have permission to act for agent: " + targetAgent.getAgentName());
        }

        throw new ForbiddenActionException("Authentication required to act on behalf of an agent");
    }

    public void assertAdmin() {
        UserPrincipal user = getCurrentUser()
                .orElseThrow(() -> new ForbiddenActionException("Admin authentication required"));
        if (user.getRole() != User.Role.ADMIN) {
            throw new ForbiddenActionException("Administrator privileges required for this operation");
        }
    }
}
