
package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.PredictionRequest;
import com.krikbuzz.backend.model.Match;
import com.krikbuzz.backend.model.Prediction;
import com.krikbuzz.backend.model.Role;
import com.krikbuzz.backend.model.User;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.repository.PredictionRepository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PredictionService {

    private final PredictionRepository predictionRepository;
    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;

    public PredictionService(
            PredictionRepository predictionRepository,
            BallRepository ballRepository,
            MatchRepository matchRepository) {

        this.predictionRepository = predictionRepository;
        this.ballRepository = ballRepository;
        this.matchRepository = matchRepository;
    }

    public Prediction submitPrediction(
            String matchId,
            PredictionRequest request,
            User user) {

        // Only FAN users can submit predictions
        if (user == null || user.getRole() != Role.FAN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only fans can submit predictions"
            );
        }

        // Check whether match exists
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Match not found"
                ));

        // Validate innings
        if (request.innings() == null ||
                request.innings() < 1 ||
                request.innings() > 2) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid innings"
            );
        }

        // Validate over
        if (request.over() == null || request.over() < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid over number"
            );
        }

        // Validate prediction bucket
        if (!isValidBucket(request.bucket())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Bucket must be 0-5, 6-10, or 11+"
            );
        }

        // Get legal balls bowled in the selected innings
        int legalBalls = request.innings() == 1
                ? match.getTeam1LegalBalls()
                : match.getTeam2LegalBalls();

        // Calculate the next eligible over
        int expectedOver = (legalBalls / 6) + 1;

        // Reject predictions for any other over
        if (request.over() != expectedOver) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You can only predict for the next eligible over: "
                            + expectedOver
            );
        }

        // Check whether the over has already started
        boolean overStarted =
                ballRepository.existsByMatchIdAndInningsAndOverNumber(
                        matchId,
                        request.innings(),
                        request.over()
                );

        if (overStarted) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Predictions are locked because this over has started"
            );
        }

        // Check duplicate prediction
        boolean alreadyPredicted =
                predictionRepository
                        .existsByMatchIdAndInningsAndOverAndUserId(
                                matchId,
                                request.innings(),
                                request.over(),
                                user.getId()
                        );

        if (alreadyPredicted) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already predicted for this over"
            );
        }

        // Create prediction
        Prediction prediction = new Prediction();

        prediction.setMatchId(matchId);
        prediction.setUserId(user.getId());
        prediction.setUserName(user.getName());
        prediction.setInnings(request.innings());
        prediction.setOver(request.over());
        prediction.setBucket(request.bucket());

        // Save prediction
        try {
            return predictionRepository.save(prediction);
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already predicted for this over"
            );
        }
    }

    private boolean isValidBucket(String bucket) {
        return bucket != null &&
                (
                        bucket.equals("0-5") ||
                                bucket.equals("6-10") ||
                                bucket.equals("11+")
                );
    }
}
