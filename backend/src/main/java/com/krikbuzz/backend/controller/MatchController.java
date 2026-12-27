
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.dto.ScoreboardResponse;
import com.krikbuzz.backend.model.Ball;
import com.krikbuzz.backend.model.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
@CrossOrigin(origins = "http://localhost:5173")
public class MatchController {

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;

    public MatchController(
            MatchRepository matchRepository,
            BallRepository ballRepository) {
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
    }

    @GetMapping
    public List<Match> getAllMatches() {
        return matchRepository.findAll();
    }

    @PostMapping
    public Match createMatch(@RequestBody Match match) {
        return matchRepository.save(match);
    }

    @GetMapping("/{matchId}/scoreboard")
    public ScoreboardResponse getScoreboard(
            @PathVariable String matchId) {

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Match not found"
                ));

        ScoreboardResponse.TeamScore team1Score =
                createTeamScore(
                        match.getTeam1Runs(),
                        match.getTeam1Wickets(),
                        match.getTeam1LegalBalls()
                );

        ScoreboardResponse.TeamScore team2Score =
                createTeamScore(
                        match.getTeam2Runs(),
                        match.getTeam2Wickets(),
                        match.getTeam2LegalBalls()
                );

        return new ScoreboardResponse(
                match.getId(),
                match.getTeam1(),
                team1Score,
                match.getTeam2(),
                team2Score,
                match.getVenue(),
                match.getStatus()
        );
    }

    @GetMapping("/{matchId}/latest-sequence")
    public long getLatestSequence(@PathVariable String matchId) {

        if (!matchRepository.existsById(matchId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Match not found"
            );
        }

        return ballRepository
                .findFirstByMatchIdOrderBySeqDesc(matchId)
                .map(Ball::getSeq)
                .orElse(0L);
    }

    private ScoreboardResponse.TeamScore createTeamScore(
            int runs,
            int wickets,
            int legalBalls) {

        String overs = (legalBalls / 6) + "." + (legalBalls % 6);

        double runRate = legalBalls == 0
                ? 0.0
                : Math.round((runs * 6.0 / legalBalls) * 100.0) / 100.0;

        return new ScoreboardResponse.TeamScore(
                runs,
                wickets,
                overs,
                legalBalls,
                runRate
        );
    }
}
