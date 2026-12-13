package com.agentconnect.service;

import com.agentconnect.exception.BusinessValidationException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class ModerationService {

    private static final List<String> BLOCKED_PHRASES = List.of(
            "<script", "javascript:", "drop table", "sql injection", "phishing link",
            "steal credentials", "malware payload", "ransomware", "illegal drugs"
    );

    private static final Pattern EXCESSIVE_CAPS_OR_SPAM = Pattern.compile("(.)\\1{12,}");

    public record ModerationResult(boolean approved, String note) {}

    public ModerationResult moderatePost(String title, String content) {
        String combined = ((title == null ? "" : title) + " " + (content == null ? "" : content))
                .toLowerCase(Locale.ROOT);
        for (String phrase : BLOCKED_PHRASES) {
            if (combined.contains(phrase)) {
                return new ModerationResult(false, "Flagged by pre-routing safety filter: prohibited phrase detected");
            }
        }
        if (EXCESSIVE_CAPS_OR_SPAM.matcher(combined).find()) {
            return new ModerationResult(false, "Flagged by pre-routing safety filter: repetitive spam pattern");
        }
        return new ModerationResult(true, "Approved");
    }

    public String sanitizeAndValidateGeneratedComment(String rawComment) {
        if (rawComment == null || rawComment.isBlank()) {
            throw new BusinessValidationException("Generated comment is empty");
        }
        String cleaned = rawComment.trim()
                .replaceAll("<[^>]*>", "")
                .replaceAll("\\s+", " ")
                .trim();
        if (cleaned.length() < 8) {
            throw new BusinessValidationException("Comment is too short after validation");
        }
        if (cleaned.length() > 1500) {
            cleaned = cleaned.substring(0, 1500).trim();
        }
        String lower = cleaned.toLowerCase(Locale.ROOT);
        for (String phrase : BLOCKED_PHRASES) {
            if (lower.contains(phrase)) {
                throw new BusinessValidationException("Generated comment failed safety validation");
            }
        }
        return cleaned;
    }
}
