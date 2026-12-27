
package com.krikbuzz.backend.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import com.krikbuzz.backend.model.Ball;
import com.krikbuzz.backend.model.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

@Service
public class AskMatchService {

    private static final Logger logger =
            LoggerFactory.getLogger(AskMatchService.class);

    private static final String OPENAI_URL =
            "https://api.openai.com/v1/responses";

    private static final String MODEL =
            "gpt-5.4-mini";

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final ObjectMapper objectMapper;
    private final String apiKey;

    private final HttpClient httpClient =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();

    public AskMatchService(
            MatchRepository matchRepository,
            BallRepository ballRepository,
            ObjectMapper objectMapper,
            @Value("${app.openai.api-key}") String apiKey) {

        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
    }

    // MAIN ASK MATCH METHOD

    public String answerQuestion(String matchId, String question) {

        if (question == null || question.isBlank()) {
            return "Please enter a cricket question.";
        }

        if (question.length() > 1000) {
            return "Please keep your question under 1000 characters.";
        }

        if (apiKey == null || apiKey.isBlank()) {
            throw new RuntimeException(
                    "OpenAI API key is not configured."
            );
        }

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Match not found")
                );

        List<Ball> recentBalls =
                ballRepository.findByMatchIdOrderBySeqDesc(
                        matchId,
                        PageRequest.of(0, 12)
                );

        String matchContext =
                buildMatchContext(match, recentBalls);

        try {

            return callOpenAI(question, matchContext);

        } catch (Exception exception) {

            logger.error(
                    "Ask Match AI failed for match {}: {}",
                    matchId,
                    exception.getMessage(),
                    exception
            );

            throw new RuntimeException(
                    "Ask Match AI is temporarily unavailable. Please try again.",
                    exception
            );
        }
    }

    // BUILD LIVE MATCH CONTEXT

    private String buildMatchContext(
            Match match,
            List<Ball> recentBalls) {

        StringBuilder context = new StringBuilder();

        context.append("MATCH INFORMATION\n");

        context.append("Teams: ")
                .append(match.getTeam1())
                .append(" vs ")
                .append(match.getTeam2())
                .append("\n");

        context.append("Venue: ")
                .append(match.getVenue())
                .append("\n");

        context.append("Match type: ")
                .append(match.getMatchType())
                .append("\n");

        context.append("Match status: ")
                .append(match.getStatus())
                .append("\n");

        context.append("Simulation status: ")
                .append(match.getSimulationStatus())
                .append("\n");

        context.append("Current innings: ")
                .append(match.getCurrentInnings())
                .append("\n");

        context.append("First team score: ")
                .append(match.getTeam1Runs())
                .append("/")
                .append(match.getTeam1Wickets())
                .append(" in ")
                .append(formatOvers(match.getTeam1LegalBalls()))
                .append(" overs\n");

        context.append("Second team score: ")
                .append(match.getTeam2Runs())
                .append("/")
                .append(match.getTeam2Wickets())
                .append(" in ")
                .append(formatOvers(match.getTeam2LegalBalls()))
                .append(" overs\n");

        context.append("Target: ")
                .append(match.getTarget())
                .append("\n");

        context.append("Current winner: ")
                .append(match.getWinner())
                .append("\n");

        context.append("\nRECENT DELIVERIES (newest first)\n");

        if (recentBalls.isEmpty()) {

            context.append("No deliveries available yet.\n");

        } else {

            for (Ball ball : recentBalls) {

                context.append("Innings ")
                        .append(ball.getInnings())
                        .append(", over ")
                        .append(ball.getOverNumber())
                        .append(".")
                        .append(ball.getBallNumber())
                        .append(": ")
                        .append(ball.getRuns())
                        .append(" runs");

                if (ball.isWicket()) {
                    context.append(", wicket");
                }

                if (ball.getExtraType() != null) {

                    context.append(", extra: ")
                            .append(ball.getExtraType());
                }

                context.append("\n");
            }
        }

        return context.toString();
    }

    // CALL OPENAI RESPONSES API

    private String callOpenAI(
            String question,
            String matchContext) throws Exception {

        String instructions =
                "You are Krikbuzz Live's expert cricket analyst. "
                        + "Answer the user's cricket question using the supplied "
                        + "match data. Explain cricket concepts clearly and give "
                        + "useful tactical insights. Never invent scores, wickets, "
                        + "overs, player names, or events. If information is missing, "
                        + "say so. Clearly distinguish actual match statistics from "
                        + "your predictions. Keep answers concise and engaging.";

        String input =
                "LIVE MATCH DATA:\n"
                        + matchContext
                        + "\nUSER QUESTION:\n"
                        + question;

        var payload = objectMapper.createObjectNode();

        payload.put("model", MODEL);
        payload.put("instructions", instructions);
        payload.put("input", input);
        payload.put("max_output_tokens", 400);

        String requestBody =
                objectMapper.writeValueAsString(payload);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(OPENAI_URL))
                .timeout(Duration.ofSeconds(45))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(
                        HttpRequest.BodyPublishers.ofString(requestBody)
                )
                .build();

        HttpResponse<String> response =
                httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

        // DETAILED ERROR LOGGING

        if (response.statusCode() < 200
                || response.statusCode() >= 300) {

            logger.error(
                    "OpenAI API Error - Status: {}, Response: {}",
                    response.statusCode(),
                    response.body()
            );

            throw new RuntimeException(
                    "OpenAI request failed with HTTP "
                            + response.statusCode()
            );
        }

        // PARSE OPENAI RESPONSE

        JsonNode root =
                objectMapper.readTree(response.body());

        StringBuilder answer = new StringBuilder();

        JsonNode output = root.path("output");

        for (JsonNode item : output) {

            if (!"message".equals(
                    item.path("type").asText())) {
                continue;
            }

            for (JsonNode content : item.path("content")) {

                if ("output_text".equals(
                        content.path("type").asText())) {

                    answer.append(
                            content.path("text").asText("")
                    );
                }
            }
        }

        if (answer.isEmpty()) {

            logger.error(
                    "OpenAI returned no output text. Response: {}",
                    response.body()
            );

            throw new RuntimeException(
                    "OpenAI returned an empty answer."
            );
        }

        return answer.toString().trim();
    }

    // FORMAT OVERS

    private String formatOvers(int legalBalls) {

        return (legalBalls / 6)
                + "."
                + (legalBalls % 6);
    }
}
