
package com.krikbuzz.backend.websocket;

import com.krikbuzz.backend.model.ChatMessage;
import com.krikbuzz.backend.repository.MatchRepository;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import tools.jackson.databind.json.JsonMapper;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final MatchRepository matchRepository;
    private final JsonMapper jsonMapper;

    // Separate WebSocket clients for each match
    private final Map<String, Set<WebSocketSession>> clients =
            new ConcurrentHashMap<>();

    public ChatWebSocketHandler(
            MatchRepository matchRepository,
            JsonMapper jsonMapper) {

        this.matchRepository = matchRepository;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void afterConnectionEstablished(
            WebSocketSession session) throws Exception {

        String matchId = extractMatchId(session);

        if (matchId == null ||
                !matchRepository.existsById(matchId)) {

            session.close(CloseStatus.BAD_DATA);
            return;
        }

        session.getAttributes().put("matchId", matchId);

        clients.computeIfAbsent(
                matchId,
                key -> ConcurrentHashMap.newKeySet()
        ).add(session);
    }

    // Broadcast an approved message to the correct match room
    public void broadcastMessage(ChatMessage message) {

        try {

            String matchId = message.getMatchId();

            Set<WebSocketSession> sessions = clients.get(matchId);

            if (sessions == null || sessions.isEmpty()) {
                return;
            }

            String json = jsonMapper.writeValueAsString(message);

            for (WebSocketSession session : sessions) {

                if (session.isOpen()) {

                    try {
                        synchronized (session) {
                            session.sendMessage(new TextMessage(json));
                        }

                    } catch (Exception exception) {
                        removeSession(session, matchId);
                    }
                }
            }

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to broadcast chat message",
                    exception
            );
        }
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status) {

        Object matchId = session.getAttributes().get("matchId");

        if (matchId != null) {
            removeSession(session, matchId.toString());
        }
    }

    @Override
    public void handleTransportError(
            WebSocketSession session,
            Throwable exception) {

        Object matchId = session.getAttributes().get("matchId");

        if (matchId != null) {
            removeSession(session, matchId.toString());
        }

        try {
            if (session.isOpen()) {
                session.close(CloseStatus.SERVER_ERROR);
            }
        } catch (Exception ignored) {
            // Session is already unavailable
        }
    }

    private void removeSession(
            WebSocketSession session,
            String matchId) {

        Set<WebSocketSession> sessions = clients.get(matchId);

        if (sessions != null) {

            sessions.remove(session);

            if (sessions.isEmpty()) {
                clients.remove(matchId, sessions);
            }
        }
    }

    private String extractMatchId(WebSocketSession session) {

        if (session.getUri() == null ||
                session.getUri().getQuery() == null) {
            return null;
        }

        String query = session.getUri().getQuery();

        for (String parameter : query.split("&")) {

            String[] parts = parameter.split("=", 2);

            if (parts.length == 2 &&
                    parts[0].equals("matchId")) {

                return URLDecoder.decode(
                        parts[1],
                        StandardCharsets.UTF_8
                );
            }
        }

        return null;
    }
}
