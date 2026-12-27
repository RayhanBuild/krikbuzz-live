
package com.krikbuzz.backend.websocket;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final LiveMatchWebSocketHandler liveMatchWebSocketHandler;
    private final ChatWebSocketHandler chatWebSocketHandler;
    private final CommentaryWebSocketHandler commentaryWebSocketHandler;

    public WebSocketConfig(
            LiveMatchWebSocketHandler liveMatchWebSocketHandler,
            ChatWebSocketHandler chatWebSocketHandler,
            CommentaryWebSocketHandler commentaryWebSocketHandler) {

        this.liveMatchWebSocketHandler = liveMatchWebSocketHandler;
        this.chatWebSocketHandler = chatWebSocketHandler;
        this.commentaryWebSocketHandler = commentaryWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(
            WebSocketHandlerRegistry registry) {

        // Live cricket scoring
        registry.addHandler(
                liveMatchWebSocketHandler,
                "/ws"
        ).setAllowedOrigins("http://localhost:5173");

        // Fan chat
        registry.addHandler(
                chatWebSocketHandler,
                "/ws/chat"
        ).setAllowedOrigins("http://localhost:5173");

        // AI-style local cricket commentary
        registry.addHandler(
                commentaryWebSocketHandler,
                "/ws/commentary"
        ).setAllowedOrigins("http://localhost:5173");
    }
}
