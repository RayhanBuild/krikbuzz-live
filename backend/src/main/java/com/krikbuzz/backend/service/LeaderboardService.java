package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.LeaderboardEntry;
import com.krikbuzz.backend.model.Prediction;
import com.krikbuzz.backend.repository.PredictionRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class LeaderboardService {

    private final PredictionRepository predictionRepository;

    public LeaderboardService(
            PredictionRepository predictionRepository) {
        this.predictionRepository = predictionRepository;
    }

    public List<LeaderboardEntry> getLeaderboard(String matchId) {

        List<Prediction> predictions =
                predictionRepository.findByMatchId(matchId);

        Map<String, UserScore> userScores = new HashMap<>();

        for (Prediction prediction : predictions) {

            String userId = prediction.getUserId();

            if (userId == null || userId.isBlank()) {
                continue;
            }

            UserScore score = userScores.computeIfAbsent(
                    userId,
                    id -> new UserScore(
                            id,
                            prediction.getUserName()
                    )
            );

            score.totalPoints += prediction.getPoints();
            score.totalPredictions++;

            if (prediction.isScored()) {
                score.scoredPredictions++;
            }

            // Keep the latest available nonblank username.
            if (prediction.getUserName() != null
                    && !prediction.getUserName().isBlank()) {
                score.userName = prediction.getUserName();
            }
        }

        List<UserScore> sortedScores =
                new ArrayList<>(userScores.values());

        sortedScores.sort(
                Comparator.comparingInt(
                                (UserScore score) -> score.totalPoints
                        ).reversed()
                        .thenComparing(
                                score -> score.userName,
                                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)
                        )
                        .thenComparing(score -> score.userId)
        );

        List<LeaderboardEntry> leaderboard = new ArrayList<>();

        int rank = 0;
        int previousPoints = Integer.MIN_VALUE;

        for (int i = 0; i < sortedScores.size(); i++) {

            UserScore score = sortedScores.get(i);

            if (score.totalPoints != previousPoints) {
                rank = i + 1;
                previousPoints = score.totalPoints;
            }

            leaderboard.add(
                    new LeaderboardEntry(
                            rank,
                            score.userId,
                            score.userName,
                            score.totalPoints,
                            score.totalPredictions,
                            score.scoredPredictions
                    )
            );
        }

        return leaderboard;
    }

    private static class UserScore {

        private final String userId;
        private String userName;
        private int totalPoints;
        private int totalPredictions;
        private int scoredPredictions;

        private UserScore(String userId, String userName) {
            this.userId = userId;
            this.userName = userName;
        }
    }
}