
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.dto.PredictionRequest;
import com.krikbuzz.backend.model.Prediction;
import com.krikbuzz.backend.model.User;
import com.krikbuzz.backend.service.PredictionService;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches")
@CrossOrigin(origins = "http://localhost:5173")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping("/{matchId}/predictions")
    public Prediction submitPrediction(
            @PathVariable String matchId,
            @Valid @RequestBody PredictionRequest request,
            @AuthenticationPrincipal User user) {

        return predictionService.submitPrediction(
                matchId,
                request,
                user
        );
    }
}
