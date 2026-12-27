package com.krikbuzz.backend.dto;

public record LeaderboardEntry(
        int rank,
        String userId,
        String userName,
        int totalPoints,
        int totalPredictions,
        int scoredPredictions
) {
}