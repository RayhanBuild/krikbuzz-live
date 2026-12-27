package com.krikbuzz.backend.service;

import com.krikbuzz.backend.model.Ball;
import com.krikbuzz.backend.model.Prediction;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.PredictionRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PredictionScoringService {

    private final BallRepository ballRepository;
    private final PredictionRepository predictionRepository;

    public PredictionScoringService(
            BallRepository ballRepository,
            PredictionRepository predictionRepository) {

        this.ballRepository = ballRepository;
        this.predictionRepository = predictionRepository;
    }

    public void scoreCompletedOver(
            String matchId,
            int innings,
            int over) {

        List<Ball> balls =
                ballRepository.findByMatchIdAndInningsAndOverNumber(
                        matchId, innings, over
                );

        long legalBalls = balls.stream()
                .filter(Ball::isLegalDelivery)
                .count();

        if (legalBalls < 6) {
            return;
        }

        int actualRuns = balls.stream()
                .mapToInt(Ball::getRuns)
                .sum();

        List<Prediction> predictions =
                predictionRepository
                        .findByMatchIdAndInningsAndOverAndScoredFalse(
                                matchId, innings, over
                        );

        for (Prediction prediction : predictions) {

            int points = calculatePoints(
                    prediction.getBucket(),
                    actualRuns
            );

            prediction.setPoints(points);
            prediction.setActualRuns(actualRuns);
            prediction.setScored(true);

            predictionRepository.save(prediction);
        }
    }

    private int calculatePoints(
            String predictedBucket,
            int actualRuns) {

        if (predictedBucket == null) {
            return 0;
        }

        String actualBucket;

        if (actualRuns <= 5) {
            actualBucket = "0-5";
        } else if (actualRuns <= 10) {
            actualBucket = "6-10";
        } else {
            actualBucket = "11+";
        }

        if (predictedBucket.equals(actualBucket)) {
            return 10;
        }

        int predictedIndex = getBucketIndex(predictedBucket);
        int actualIndex = getBucketIndex(actualBucket);

        if (predictedIndex == -1) {
            return 0;
        }

        if (Math.abs(predictedIndex - actualIndex) == 1) {
            return 3;
        }

        return 0;
    }

    private int getBucketIndex(String bucket) {

        return switch (bucket) {
            case "0-5" -> 0;
            case "6-10" -> 1;
            case "11+" -> 2;
            default -> -1;
        };
    }
}