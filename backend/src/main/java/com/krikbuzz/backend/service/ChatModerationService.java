
package com.krikbuzz.backend.service;

import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class ChatModerationService {

    private static final int MAX_MESSAGE_LENGTH = 500;

    private static final Set<String> BLOCKED_WORDS = Set.of(
            "fuck",
            "fucking",
            "shit",
            "bitch",
            "asshole",
            "bastard"
    );

    private static final Pattern THREAT_PATTERN = Pattern.compile(
            "\\b("
                    + "i will kill you|"
                    + "i want to kill you|"
                    + "i am going to kill you|"
                    + "i'm going to kill you|"
                    + "i will hurt you|"
                    + "i want to hurt you|"
                    + "i am going to hurt you|"
                    + "i'm going to hurt you|"
                    + "i will attack you|"
                    + "i am going to attack you|"
                    + "i'm going to attack you"
                    + ")\\b",
            Pattern.CASE_INSENSITIVE
    );

    public boolean isMessageAllowed(String message) {

        if (message == null || message.isBlank()) {
            return false;
        }

        String normalized = message
                .toLowerCase(Locale.ROOT)
                .trim();

        if (normalized.length() > MAX_MESSAGE_LENGTH) {
            return false;
        }

        // Block configured abusive words.
        String[] words = normalized.split("[^a-z0-9']+");

        for (String word : words) {

            if (BLOCKED_WORDS.contains(word)) {
                return false;
            }
        }

        // Block explicit threats.
        if (THREAT_PATTERN.matcher(normalized).find()) {
            return false;
        }

        return true;
    }
}
