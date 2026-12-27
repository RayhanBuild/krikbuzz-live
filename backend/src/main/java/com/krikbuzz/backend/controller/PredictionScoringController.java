
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.service.PredictionScoringService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/matches")
@CrossOrigin(origins = "http://localhost:5173")
public class PredictionScoringController {

    private final PredictionScoringService scoringService;
    private final MatchRepository matchRepository;

    public PredictionScoringController(
            PredictionScoringService scoringService,
            MatchRepository matchRepository) {

        this.scoringService = scoringService;
        this.matchRepository = matchRepository;
    }

    @PostMapping("/{matchId}/innings/{innings}/overs/{over}/score")
    public Map<String, String> scoreOver(
            @PathVariable String matchId,
            @PathVariable int innings,
            @PathVariable int over) {

        if (!matchRepository.existsById(matchId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Match not found"
            );
        }

        if (innings < 1 || innings > 2 || over < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid innings or over number"
            );
        }

        scoringService.scoreCompletedOver(
                matchId,
                innings,
                over
        );

        return Map.of(
                "message",
                "Prediction scoring process completed",
                "matchId",
                matchId,
                "innings",
                String.valueOf(innings),
                "over",
                String.valueOf(over)
        );
    }
}
