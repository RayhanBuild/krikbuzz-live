
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.dto.AskMatchRequest;
import com.krikbuzz.backend.service.AskMatchService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/matches")
@CrossOrigin(origins = "http://localhost:5173")
public class AskMatchController {

    private final AskMatchService askMatchService;

    public AskMatchController(AskMatchService askMatchService) {
        this.askMatchService = askMatchService;
    }

    @PostMapping("/{matchId}/ask")
    public Map<String, String> askMatch(
            @PathVariable String matchId,
            @RequestBody AskMatchRequest request) {

        if (request == null
                || request.getQuestion() == null
                || request.getQuestion().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question cannot be empty"
            );
        }

        try {

            String answer = askMatchService.answerQuestion(
                    matchId,
                    request.getQuestion()
            );

            return Map.of(
                    "matchId", matchId,
                    "question", request.getQuestion(),
                    "answer", answer
            );

        } catch (IllegalArgumentException exception) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    exception.getMessage()
            );
        }
    }
}
