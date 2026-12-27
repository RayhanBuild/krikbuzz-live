
package com.krikbuzz.backend.service;

import com.krikbuzz.backend.model.Ball;
import com.krikbuzz.backend.model.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;

import jakarta.annotation.PreDestroy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

@Service
public class MatchSimulationService {

    private static final Logger logger =
            LoggerFactory.getLogger(MatchSimulationService.class);

    private static final int MAX_OVERS = 50;
    private static final int MAX_LEGAL_BALLS = MAX_OVERS * 6;
    private static final long DELIVERY_INTERVAL_SECONDS = 5;

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final BallService ballService;

    private final ScheduledExecutorService scheduler =
            Executors.newScheduledThreadPool(4);

    private final ConcurrentMap<String, ScheduledFuture<?>> tasks =
            new ConcurrentHashMap<>();

    private final ConcurrentMap<String, Object> matchLocks =
            new ConcurrentHashMap<>();

    public MatchSimulationService(
            MatchRepository matchRepository,
            BallRepository ballRepository,
            BallService ballService) {

        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.ballService = ballService;
    }

    // RECOVER RUNNING SIMULATIONS AFTER BACKEND RESTART

    @EventListener(ApplicationReadyEvent.class)
    public void recoverRunningSimulations() {

        logger.info("Checking for simulations to recover...");

        for (Match match : matchRepository.findAll()) {

            if (!"RUNNING".equalsIgnoreCase(
                    match.getSimulationStatus())) {
                continue;
            }

            String matchId = match.getId();

            if (matchId == null || tasks.containsKey(matchId)) {
                continue;
            }

            synchronized (getLock(matchId)) {

                if (tasks.containsKey(matchId)) {
                    continue;
                }

                logger.info(
                        "Recovering simulation for match: {}",
                        matchId
                );

                scheduleSimulation(matchId);
            }
        }
    }

    // START: ONLY FRESH ODI MATCHES ARE ALLOWED

    public Match startSimulation(String matchId) {

        synchronized (getLock(matchId)) {

            Match match = getMatch(matchId);

            if (!"ODI".equalsIgnoreCase(match.getMatchType())) {
                throw new IllegalStateException(
                        "Only ODI matches can be simulated"
                );
            }

            if (tasks.containsKey(matchId)) {
                throw new IllegalStateException(
                        "Simulation is already running"
                );
            }

            if (ballRepository
                    .findFirstByMatchIdOrderBySeqDesc(matchId)
                    .isPresent()
                    || !isFreshMatch(match)) {

                throw new IllegalStateException(
                        "Simulation can only start on a fresh match"
                );
            }

            if ("COMPLETED".equalsIgnoreCase(
                    match.getSimulationStatus())) {

                throw new IllegalStateException(
                        "Match simulation is already completed"
                );
            }

            match.setCurrentInnings(1);
            match.setTarget(0);
            match.setWinner(null);
            match.setResult(null);
            match.setStatus("LIVE");
            match.setSimulationStatus("RUNNING");

            matchRepository.save(match);

            scheduleSimulation(matchId);

            return match;
        }
    }

    // PAUSE

    public Match pauseSimulation(String matchId) {

        synchronized (getLock(matchId)) {

            Match match = getMatch(matchId);

            if (!"RUNNING".equalsIgnoreCase(
                    match.getSimulationStatus())) {

                throw new IllegalStateException(
                        "Simulation is not running"
                );
            }

            cancelTask(matchId);

            match.setSimulationStatus("PAUSED");

            return matchRepository.save(match);
        }
    }

    // RESUME

    public Match resumeSimulation(String matchId) {

        synchronized (getLock(matchId)) {

            Match match = getMatch(matchId);

            if (!"PAUSED".equalsIgnoreCase(
                    match.getSimulationStatus())) {

                throw new IllegalStateException(
                        "Only paused simulations can be resumed"
                );
            }

            match.setSimulationStatus("RUNNING");

            matchRepository.save(match);

            scheduleSimulation(matchId);

            return match;
        }
    }

    // STOP

    public Match stopSimulation(String matchId) {

        synchronized (getLock(matchId)) {

            Match match = getMatch(matchId);

            cancelTask(matchId);

            if (!"COMPLETED".equalsIgnoreCase(
                    match.getSimulationStatus())) {

                match.setSimulationStatus("STOPPED");
            }

            return matchRepository.save(match);
        }
    }

    // SCHEDULE SIMULATION

    private void scheduleSimulation(String matchId) {

        ScheduledFuture<?> future =
                scheduler.scheduleAtFixedRate(
                        () -> simulateDelivery(matchId),
                        DELIVERY_INTERVAL_SECONDS,
                        DELIVERY_INTERVAL_SECONDS,
                        TimeUnit.SECONDS
                );

        tasks.put(matchId, future);

        logger.info(
                "Simulation scheduled for match: {}",
                matchId
        );
    }

    // SIMULATE ONE DELIVERY

    private void simulateDelivery(String matchId) {

        synchronized (getLock(matchId)) {

            try {

                Match match = getMatch(matchId);

                if (!"RUNNING".equalsIgnoreCase(
                        match.getSimulationStatus())) {
                    return;
                }

                int innings = match.getCurrentInnings();

                // Check whether the innings has already finished.

                if (isInningsFinished(match, innings)) {
                    handleInningsCompletion(match);
                    return;
                }

                Ball ball = generateRandomBall(matchId, innings);

                // Save ball and broadcast through BallService.

                ballService.saveSimulatedBall(ball);

                // Reload latest scoreboard.

                match = getMatch(matchId);

                if (innings == 1) {

                    if (isInningsFinished(match, 1)) {
                        handleInningsCompletion(match);
                    }

                } else {

                    int secondInningsRuns = match.getTeam2Runs();

                    if (secondInningsRuns >= match.getTarget()
                            || isInningsFinished(match, 2)) {

                        finishMatch(match);
                    }
                }

            } catch (Exception e) {

                logger.error(
                        "Simulation failed for match: {}",
                        matchId,
                        e
                );

                stopAfterError(matchId);
            }
        }
    }

    // GENERATE REALISTIC WEIGHTED DELIVERY OUTCOMES

    private Ball generateRandomBall(String matchId, int innings) {

        Ball ball = new Ball();

        ball.setMatchId(matchId);
        ball.setInnings(innings);

        int outcome = ThreadLocalRandom.current().nextInt(100);

        ball.setRuns(0);
        ball.setBatsmanRuns(0);
        ball.setExtraRuns(0);
        ball.setWicket(false);
        ball.setWicketType(null);
        ball.setExtraType(null);

        if (outcome < 30) {

            // Dot ball
            setRuns(ball, 0);

        } else if (outcome < 55) {

            // Single
            setRuns(ball, 1);

        } else if (outcome < 65) {

            // Two runs
            setRuns(ball, 2);

        } else if (outcome < 70) {

            // Three runs
            setRuns(ball, 3);

        } else if (outcome < 83) {

            // Four
            setRuns(ball, 4);

        } else if (outcome < 88) {

            // Six
            setRuns(ball, 6);

        } else if (outcome < 92) {

            // Wide
            ball.setRuns(1);
            ball.setExtraRuns(1);
            ball.setExtraType("WIDE");

        } else if (outcome < 95) {

            // No-ball
            ball.setRuns(1);
            ball.setExtraRuns(1);
            ball.setExtraType("NO_BALL");

        } else if (outcome < 98) {

            // Wicket
            ball.setRuns(0);
            ball.setWicket(true);
            ball.setWicketType("BOWLED");

        } else {

            // Bye
            ball.setRuns(1);
            ball.setExtraRuns(1);
            ball.setExtraType("BYE");
        }

        return ball;
    }

    private void setRuns(Ball ball, int runs) {

        ball.setRuns(runs);
        ball.setBatsmanRuns(runs);
    }

    // CHECK INNINGS COMPLETION

    private boolean isInningsFinished(Match match, int innings) {

        if (innings == 1) {

            return match.getTeam1Wickets() >= 10
                    || match.getTeam1LegalBalls() >= MAX_LEGAL_BALLS;

        } else {

            return match.getTeam2Wickets() >= 10
                    || match.getTeam2LegalBalls() >= MAX_LEGAL_BALLS;
        }
    }

    // HANDLE INNINGS COMPLETION

    private void handleInningsCompletion(Match match) {

        if (match.getCurrentInnings() == 1) {

            // First innings completed: prepare second innings.

            match.setCurrentInnings(2);
            match.setTarget(match.getTeam1Runs() + 1);

            matchRepository.save(match);

            logger.info(
                    "First innings completed for match {}. Target: {}",
                    match.getId(),
                    match.getTarget()
            );

        } else {

            finishMatch(match);
        }
    }

    // FINISH MATCH

    private void finishMatch(Match match) {

        int team1Runs = match.getTeam1Runs();
        int team2Runs = match.getTeam2Runs();

        if (team2Runs >= match.getTarget()) {

            match.setWinner(match.getTeam2());

            match.setResult(
                    match.getTeam2() + " won by "
                            + (10 - match.getTeam2Wickets())
                            + " wickets"
            );

        } else if (team1Runs > team2Runs) {

            match.setWinner(match.getTeam1());

            match.setResult(
                    match.getTeam1() + " won by "
                            + (team1Runs - team2Runs)
                            + " runs"
            );

        } else {

            match.setWinner(null);
            match.setResult("Match tied");
        }

        match.setStatus("COMPLETED");
        match.setSimulationStatus("COMPLETED");

        matchRepository.save(match);

        cancelTask(match.getId());

        logger.info(
                "Match {} completed. Result: {}",
                match.getId(),
                match.getResult()
        );
    }

    // CHECK WHETHER MATCH IS FRESH

    private boolean isFreshMatch(Match match) {

        return match.getTeam1Runs() == 0
                && match.getTeam1Wickets() == 0
                && match.getTeam1LegalBalls() == 0
                && match.getTeam2Runs() == 0
                && match.getTeam2Wickets() == 0
                && match.getTeam2LegalBalls() == 0;
    }

    // GET MATCH

    private Match getMatch(String matchId) {

        return matchRepository.findById(matchId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Match not found")
                );
    }

    // GET MATCH LOCK

    private Object getLock(String matchId) {

        return matchLocks.computeIfAbsent(
                matchId,
                id -> new Object()
        );
    }

    // CANCEL SCHEDULED TASK

    private void cancelTask(String matchId) {

        ScheduledFuture<?> future = tasks.remove(matchId);

        if (future != null) {
            future.cancel(false);
        }
    }

    // HANDLE SIMULATION ERROR

    private void stopAfterError(String matchId) {

        cancelTask(matchId);

        Match match = matchRepository.findById(matchId).orElse(null);

        if (match != null
                && !"COMPLETED".equalsIgnoreCase(
                match.getSimulationStatus())) {

            match.setSimulationStatus("STOPPED");
            matchRepository.save(match);
        }
    }

    // SHUTDOWN

    @PreDestroy
    public void shutdown() {

        scheduler.shutdownNow();

        logger.info("Match simulation scheduler shut down.");
    }
}
