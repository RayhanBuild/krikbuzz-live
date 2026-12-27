
package com.krikbuzz.backend.websocket;

import com.krikbuzz.backend.model.Ball;
import com.krikbuzz.backend.repository.BallRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LiveMatchWebSocketHandler extends TextWebSocketHandler {

    private final BallRepository ballRepository;
    private final JsonMapper jsonMapper;

    private final Map<String, Set<ClientState>> clients =
            new ConcurrentHashMap<>();

    public LiveMatchWebSocketHandler(
            BallRepository ballRepository,
            JsonMapper jsonMapper) {

        this.ballRepository = ballRepository;
        this.jsonMapper = jsonMapper;
    }

    private static class ClientState {

        private final WebSocketSession session;
        private final String matchId;

        private boolean replaying = true;
        private long lastSentSeq;

        private final List<Ball> pendingBalls = new ArrayList<>();

        private ClientState(
                WebSocketSession session,
                String matchId,
                long since) {

            this.session = session;
            this.matchId = matchId;
            this.lastSentSeq = since;
        }
    }

    @Override
    public void afterConnectionEstablished(
            WebSocketSession session) throws Exception {

        String query = session.getUri().getRawQuery();

        Map<String, String> params = parseQuery(query);

        String matchId = params.get("matchId");

        if (matchId == null || matchId.isBlank()) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        long since;

        try {
            since = Long.parseLong(
                    params.getOrDefault("since", "0"));

            if (since < 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException exception) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        ClientState client = new ClientState(
                session, matchId, since);

        clients.computeIfAbsent(
                matchId,
                key -> ConcurrentHashMap.newKeySet()
        ).add(client);

        try {

            List<Ball> missedBalls = ballRepository
                    .findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                            matchId, since);

            for (Ball ball : missedBalls) {
                sendIfNew(client, ball);
            }

            completeReplay(client);

        } catch (Exception exception) {

            removeClient(client);

            if (session.isOpen()) {
                session.close(CloseStatus.SERVER_ERROR);
            }

            throw exception;
        }
    }

    public void broadcastBall(Ball ball) {

        Set<ClientState> matchClients =
                clients.get(ball.getMatchId());

        if (matchClients == null) {
            return;
        }

        for (ClientState client : matchClients) {

            synchronized (client) {

                if (!client.session.isOpen()) {
                    continue;
                }

                if (client.replaying) {

                    client.pendingBalls.add(ball);

                } else {

                    try {
                        sendIfNew(client, ball);

                    } catch (IOException exception) {

                        removeClient(client);

                        try {
                            client.session.close(
                                    CloseStatus.SERVER_ERROR);
                        } catch (IOException ignored) {
                        }
                    }
                }
            }
        }
    }

    private void completeReplay(ClientState client)
            throws IOException {

        synchronized (client) {

            client.pendingBalls.sort(
                    Comparator.comparingLong(Ball::getSeq));

            for (Ball ball : client.pendingBalls) {
                sendIfNew(client, ball);
            }

            client.pendingBalls.clear();

            client.replaying = false;
        }
    }

    private void sendIfNew(ClientState client, Ball ball)
            throws IOException {

        synchronized (client) {

            if (ball.getSeq() <= client.lastSentSeq) {
                return;
            }

            Map<String, Object> message = new LinkedHashMap<>();

            message.put("type", "ball");
            message.put("id", ball.getId());
            message.put("matchId", ball.getMatchId());
            message.put("innings", ball.getInnings());
            message.put("overNumber", ball.getOverNumber());
            message.put("ballNumber", ball.getBallNumber());
            message.put("seq", ball.getSeq());
            message.put("runs", ball.getRuns());
            message.put("batsmanRuns", ball.getBatsmanRuns());
            message.put("extraRuns", ball.getExtraRuns());
            message.put("wicket", ball.isWicket());
            message.put("wicketType", ball.getWicketType());
            message.put("extraType", ball.getExtraType());
            message.put("legalDelivery", ball.isLegalDelivery());
            message.put("createdAt", ball.getCreatedAt());

            client.session.sendMessage(
                    new TextMessage(
                            jsonMapper.writeValueAsString(message)));

            client.lastSentSeq = ball.getSeq();
        }
    }

    private Map<String, String> parseQuery(String query) {

        Map<String, String> params = new ConcurrentHashMap<>();

        if (query == null || query.isBlank()) {
            return params;
        }

        for (String pair : query.split("&")) {

            String[] parts = pair.split("=", 2);

            String key = URLDecoder.decode(
                    parts[0], StandardCharsets.UTF_8);

            String value = parts.length > 1
                    ? URLDecoder.decode(
                    parts[1], StandardCharsets.UTF_8)
                    : "";

            params.put(key, value);
        }

        return params;
    }

    private void removeClient(ClientState client) {

        Set<ClientState> matchClients =
                clients.get(client.matchId);

        if (matchClients != null) {

            matchClients.remove(client);

            if (matchClients.isEmpty()) {
                clients.remove(client.matchId, matchClients);
            }
        }
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status) {

        clients.values().forEach(matchClients ->
                matchClients.removeIf(
                        client -> client.session.getId()
                                .equals(session.getId())
                )
        );

        clients.entrySet().removeIf(
                entry -> entry.getValue().isEmpty()
        );
    }

    @Override
    public void handleTransportError(
            WebSocketSession session,
            Throwable exception) throws Exception {

        if (session.isOpen()) {
            session.close(CloseStatus.SERVER_ERROR);
        }
    }
}
