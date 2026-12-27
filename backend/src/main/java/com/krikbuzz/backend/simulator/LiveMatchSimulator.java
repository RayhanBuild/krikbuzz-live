
package com.krikbuzz.backend.simulator;

import com.krikbuzz.backend.model.Ball;
import com.krikbuzz.backend.model.Match;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.service.BallService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

@Component
public class LiveMatchSimulator {

    private static final Logger log =
            LoggerFactory.getLogger(LiveMatchSimulator.class);

    private final MatchRepository matchRepository;
    private final BallService ballService;

    public LiveMatchSimulator(
            MatchRepository matchRepository,
            BallService ballService) {

        this.matchRepository = matchRepository;
        this.ballService = ballService;
    }

    // Automatically generate one delivery every 3 seconds.
    @Scheduled(fixedRate = 3000, initialDelay = 3000)
    public void runSimulator() {

        matchRepository.findAll().stream()
                .filter(match ->
                        "LIVE".equalsIgnoreCase(match.getStatus()))
                .findFirst()
                .ifPresent(match -> {
                    try {
                        Ball ball = generateBall(match.getId());
                        Ball savedBall = ballService.saveBall(ball);

                        log.info(
                                "SIMULATOR | Match: {} | Seq: {} | Runs: {} | Wicket: {}",
                                savedBall.getMatchId(),
                                savedBall.getSeq(),
                                savedBall.getRuns(),
                                savedBall.isWicket()
                        );

                    } catch (Exception exception) {
                        log.error("Simulator delivery failed", exception);
                    }
                });
    }

    // Used by the admin simulate API as well.
    public synchronized Ball simulateOneBall(String matchId) {

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Match not found"));

        if (!"LIVE".equalsIgnoreCase(match.getStatus())) {
            throw new IllegalStateException("Match is not live");
        }

        Ball ball = generateBall(matchId);

        return ballService.saveBall(ball);
    }

    private Ball generateBall(String matchId) {

        Ball ball = new Ball();

        ball.setMatchId(matchId);
        ball.setInnings(1);

        int outcome = ThreadLocalRandom.current().nextInt(100);

        // Dot ball: 0-34
        if (outcome < 35) {
            setRuns(ball, 0, 0);

            // Single: 35-59
        } else if (outcome < 60) {
            setRuns(ball, 1, 0);

            // Two runs: 60-69
        } else if (outcome < 70) {
            setRuns(ball, 2, 0);

            // Three runs: 70-72
        } else if (outcome < 73) {
            setRuns(ball, 3, 0);

            // Four: 73-85
        } else if (outcome < 86) {
            setRuns(ball, 4, 0);

            // Six: 86-91
        } else if (outcome < 92) {
            setRuns(ball, 6, 0);

            // Wide: 92-95
        } else if (outcome < 96) {
            setRuns(ball, 0, 1);
            ball.setExtraType("WIDE");

            // No ball: 96-98
        } else if (outcome < 99) {
            setRuns(ball, 0, 1);
            ball.setExtraType("NO_BALL");

            // Wicket: 99
        } else {
            setRuns(ball, 0, 0);
            ball.setWicket(true);
            ball.setWicketType("BOWLED");
        }

        return ball;
    }

    private void setRuns(Ball ball, int batsmanRuns, int extraRuns) {

        ball.setBatsmanRuns(batsmanRuns);
        ball.setExtraRuns(extraRuns);
        ball.setRuns(batsmanRuns + extraRuns);
    }
}
