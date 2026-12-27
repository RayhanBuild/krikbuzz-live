
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.model.Ball;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.service.BallService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
@CrossOrigin(origins = "http://localhost:5173")
public class BallController {

    private final BallService ballService;
    private final MatchRepository matchRepository;

    public BallController(
            BallService ballService,
            MatchRepository matchRepository) {
        this.ballService = ballService;
        this.matchRepository = matchRepository;
    }

    @GetMapping("/{matchId}/balls")
    public Map<String, List<Ball>> getBalls(
            @PathVariable String matchId,
            @RequestParam(defaultValue = "0") long since) {

        System.out.println("BALL CONTROLLER REACHED - since = " + since);

        if (since < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sequence number cannot be negative"
            );
        }

        if (!matchRepository.existsById(matchId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Match not found"
            );
        }

        List<Ball> balls = ballService.getBallsSince(matchId, since);

        return Map.of("balls", balls);
    }

    @PostMapping("/{matchId}/balls")
    public Ball addBall(
            @PathVariable String matchId,
            @RequestBody Ball ball) {

        ball.setMatchId(matchId);

        try {
            return ballService.saveBall(ball);

        } catch (IllegalStateException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }
}
