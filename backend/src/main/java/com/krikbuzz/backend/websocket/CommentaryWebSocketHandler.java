
package com.krikbuzz.backend.websocket;

import tools.jackson.databind.json.JsonMapper;
import com.krikbuzz.backend.model.Commentary;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CommentaryWebSocketHandler
        extends TextWebSocketHandler {

    private final JsonMapper objectMapper;

    private final ConcurrentHashMap<String, Set<WebSocketSession>>
            sessions = new ConcurrentHashMap<>();

    public CommentaryWebSocketHandler(JsonMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(
            WebSocketSession session) {

        String matchId = getMatchId(session);

        if (matchId == null || matchId.isBlank()) {
            closeSession(session);
            return;
        }

        sessions.computeIfAbsent(
                matchId,
                key -> ConcurrentHashMap.newKeySet()
        ).add(session);
    }

    public void broadcastCommentary(Commentary commentary) {

        Set<WebSocketSession> matchSessions =
                sessions.get(commentary.getMatchId());

        if (matchSessions == null || matchSessions.isEmpty()) {
            return;
        }

        try {

            String message =
                    objectMapper.writeValueAsString(commentary);

            for (WebSocketSession session : matchSessions) {

                if (!session.isOpen()) {
                    matchSessions.remove(session);
                    continue;
                }

                try {

                    synchronized (session) {
                        session.sendMessage(new TextMessage(message));
                    }

                } catch (IOException exception) {
                    closeSession(session);
                }
            }

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Failed to broadcast commentary",
                    exception
            );
        }
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status) {

        String matchId = getMatchId(session);

        if (matchId == null) {
            return;
        }

        Set<WebSocketSession> matchSessions =
                sessions.get(matchId);

        if (matchSessions != null) {

            matchSessions.remove(session);

            if (matchSessions.isEmpty()) {
                sessions.remove(matchId, matchSessions);
            }
        }
    }

    private String getMatchId(WebSocketSession session) {

        if (session.getUri() == null ||
                session.getUri().getQuery() == null) {
            return null;
        }

        String[] parameters =
                session.getUri().getQuery().split("&");

        for (String parameter : parameters) {

            String[] parts = parameter.split("=", 2);

            if (parts.length == 2 &&
                    parts[0].equals("matchId")) {

                return parts[1];
            }
        }

        return null;
    }

    private void closeSession(WebSocketSession session) {

        try {

            if (session.isOpen()) {
                session.close();
            }

        } catch (IOException ignored) {
            // Session is already unavailable.
        }
    }
}
