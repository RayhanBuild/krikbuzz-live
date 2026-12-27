package com.krikbuzz.backend.dto;

public record ScoreboardResponse(
        String matchId,
        String team1,
        TeamScore team1Score,
        String team2,
        TeamScore team2Score,
        String venue,
        String status
) {
    public record TeamScore(
            int runs,
            int wickets,
            String overs,
            int legalBalls,
            double runRate
    ) {
    }
}