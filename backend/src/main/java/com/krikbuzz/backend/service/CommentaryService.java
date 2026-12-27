
package com.krikbuzz.backend.service;

import com.krikbuzz.backend.model.Ball;
import com.krikbuzz.backend.model.Commentary;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.CommentaryRepository;
import com.krikbuzz.backend.websocket.CommentaryWebSocketHandler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CommentaryService {

    private static final Logger logger =
            LoggerFactory.getLogger(CommentaryService.class);

    private final CommentaryRepository commentaryRepository;
    private final BallRepository ballRepository;
    private final CommentaryWebSocketHandler commentaryWebSocketHandler;

    public CommentaryService(
            CommentaryRepository commentaryRepository,
            BallRepository ballRepository,
            CommentaryWebSocketHandler commentaryWebSocketHandler) {

        this.commentaryRepository = commentaryRepository;
        this.ballRepository = ballRepository;
        this.commentaryWebSocketHandler = commentaryWebSocketHandler;
    }

    @Async("commentaryExecutor")
    public void processBall(Ball ball) {

        try {

            if (commentaryRepository.existsByMatchIdAndSeq(
                    ball.getMatchId(), ball.getSeq())) {
                return;
            }

            String commentaryText = generateCommentary(ball);

            Commentary commentary = new Commentary(
                    ball.getMatchId(),
                    ball.getInnings(),
                    ball.getOverNumber(),
                    ball.getBallNumber(),
                    ball.getSeq(),
                    "TEMPLATE",
                    commentaryText
            );

            Commentary savedCommentary =
                    commentaryRepository.save(commentary);

            logger.info(
                    "Commentary saved: match={}, seq={}",
                    ball.getMatchId(),
                    ball.getSeq()
            );

            try {
                commentaryWebSocketHandler.broadcastCommentary(
                        savedCommentary
                );

            } catch (Exception broadcastException) {

                logger.error(
                        "Commentary broadcast failed: match={}, seq={}",
                        ball.getMatchId(),
                        ball.getSeq(),
                        broadcastException
                );
            }

        } catch (Exception exception) {

            logger.error(
                    "Commentary processing failed for match {}, seq {}",
                    ball.getMatchId(),
                    ball.getSeq(),
                    exception
            );
        }
    }

    private String generateCommentary(Ball ball) {

        String event = identifyEvent(ball);

        return switch (event) {

            case "WICKET_AND_OVER" ->
                    "WICKET! A dramatic end to the over as the batting side loses a player.";

            case "WICKET" ->
                    "OUT! A wicket falls! The batting side loses an important player.";

            case "SIX_AND_OVER" ->
                    "SIX! A huge hit to finish the over in style.";

            case "SIX" ->
                    "SIX! What a powerful hit! The ball sails over the boundary.";

            case "FOUR_AND_OVER" ->
                    "FOUR! A boundary brings the over to an exciting finish.";

            case "FOUR" ->
                    "FOUR! Beautifully struck and it races away to the boundary.";

            case "OVER_COMPLETED" ->
                    "End of the over. The teams prepare for the next phase of play.";

            default -> generateOrdinaryCommentary(ball);
        };
    }

    private String identifyEvent(Ball ball) {

        boolean completedOver = false;

        if (ball.isLegalDelivery()) {

            List<Ball> overBalls =
                    ballRepository.findByMatchIdAndInningsAndOverNumber(
                            ball.getMatchId(),
                            ball.getInnings(),
                            ball.getOverNumber()
                    );

            long legalDeliveries = overBalls.stream()
                    .filter(Ball::isLegalDelivery)
                    .count();

            completedOver = legalDeliveries == 6;
        }

        if (ball.isWicket() && completedOver) {
            return "WICKET_AND_OVER";
        }

        if (ball.isWicket()) {
            return "WICKET";
        }

        if (ball.getBatsmanRuns() == 6 && completedOver) {
            return "SIX_AND_OVER";
        }

        if (ball.getBatsmanRuns() == 6) {
            return "SIX";
        }

        if (ball.getBatsmanRuns() == 4 && completedOver) {
            return "FOUR_AND_OVER";
        }

        if (ball.getBatsmanRuns() == 4) {
            return "FOUR";
        }

        if (completedOver) {
            return "OVER_COMPLETED";
        }

        return "ORDINARY";
    }

    private String generateOrdinaryCommentary(Ball ball) {

        String extraType = ball.getExtraType();

        if ("WIDE".equals(extraType)) {
            return "Wide delivery! An extra run is added to the total.";
        }

        if ("NO_BALL".equals(extraType)) {
            return "No-ball! An extra run is added to the total.";
        }

        if ("BYE".equals(extraType)) {
            return "Byes taken. Runs added to the team's total.";
        }

        if ("LEG_BYE".equals(extraType)) {
            return "Leg-byes taken. Runs added to the team's total.";
        }

        return switch (ball.getRuns()) {

            case 0 -> "Dot ball! No runs from this delivery.";

            case 1 -> "A quick single taken.";

            case 2 -> "Two runs added to the scoreboard.";

            case 3 -> "Three runs taken. Excellent running between the wickets.";

            default -> ball.getRuns() + " runs added to the total.";
        };
    }
}
