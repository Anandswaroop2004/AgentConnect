package com.agentconnect.security;

import java.security.Principal;

public record AgentPrincipal(
        Long agentId,
        String agentName,
        String companyName,
        boolean active
) implements Principal {
    @Override
    public String getName() {
        return agentName;
    }
}
