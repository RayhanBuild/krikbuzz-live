package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.dto.LeaderboardEntry;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.service.LeaderboardService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
@CrossOrigin(origins = "http://localhost:5173")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;
    private final MatchRepository matchRepository;

    public LeaderboardController(
            LeaderboardService leaderboardService,
            MatchRepository matchRepository) {

        this.leaderboardService = leaderboardService;
        this.matchRepository = matchRepository;
    }

    @GetMapping("/{matchId}/leaderboard")
    public List<LeaderboardEntry> getLeaderboard(
            @PathVariable String matchId) {

        if (!matchRepository.existsById(matchId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Match not found"
            );
        }

        return leaderboardService.getLeaderboard(matchId);
    }
}