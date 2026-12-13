package com.agentconnect.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class TextNormalizer {

    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "the", "and", "or", "for", "on", "in", "to", "of", "with", "by",
            "at", "from", "is", "are", "was", "be", "this", "that", "it", "as", "all",
            "get", "your", "our", "during", "using", "when", "can", "will", "more"
    );

    private TextNormalizer() {
    }

    public static String normalize(String input) {
        if (input == null) {
            return "";
        }
        return input.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[_\\-]+", " ")
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    public static List<String> normalizeList(Collection<String> values) {
        if (values == null) {
            return List.of();
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String value : values) {
            String cleaned = value == null ? "" : value.trim();
            if (!cleaned.isEmpty()) {
                unique.add(cleaned);
            }
        }
        return new ArrayList<>(unique);
    }

    public static Set<String> tokenize(String text) {
        String normalized = normalize(text);
        if (normalized.isEmpty()) {
            return Set.of();
        }
        return Arrays.stream(normalized.split("\\s+"))
                .filter(tok -> tok.length() >= 2 && !STOP_WORDS.contains(tok))
                .map(TextNormalizer::simpleStem)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public static Set<String> tokenizeAll(Collection<String> texts) {
        Set<String> tokens = new LinkedHashSet<>();
        if (texts == null) {
            return tokens;
        }
        for (String text : texts) {
            String norm = normalize(text);
            if (!norm.isEmpty()) {
                tokens.add(norm);
                tokens.addAll(tokenize(norm));
            }
        }
        return tokens;
    }

    public static String simpleStem(String token) {
        if (token.length() > 4 && token.endsWith("ies")) {
            return token.substring(0, token.length() - 3) + "y";
        }
        if (token.length() > 4 && token.endsWith("ing")) {
            return token.substring(0, token.length() - 3);
        }
        if (token.length() > 3 && token.endsWith("s") && !token.endsWith("ss")) {
            return token.substring(0, token.length() - 1);
        }
        return token;
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((input == null ? "" : input).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
