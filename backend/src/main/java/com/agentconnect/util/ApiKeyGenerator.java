package com.agentconnect.util;

import java.security.SecureRandom;
import java.util.Base64;

public final class ApiKeyGenerator {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private ApiKeyGenerator() {
    }

    public static String generateRawKey(String prefix) {
        byte[] randomBytes = new byte[24];
        SECURE_RANDOM.nextBytes(randomBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        String safePrefix = (prefix == null || prefix.isBlank()) ? "ac_live_" : prefix;
        return safePrefix + token;
    }

    public static String extractPrefix(String rawKey) {
        if (rawKey == null || rawKey.length() <= 14) {
            return "ac_***";
        }
        return rawKey.substring(0, 14) + "...";
    }
}
