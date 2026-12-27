
package com.krikbuzz.backend.websocket;

import org.springframework.beans.factory.annotation.Value;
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

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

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

        String[] allowedOrigins = {
                "http://localhost:5173",
                frontendUrl
        };

        // Live cricket scoring
        registry.addHandler(
                liveMatchWebSocketHandler,
                "/ws"
        ).setAllowedOrigins(allowedOrigins);

        // Fan chat
        registry.addHandler(
                chatWebSocketHandler,
                "/ws/chat"
        ).setAllowedOrigins(allowedOrigins);

        // Live commentary
        registry.addHandler(
                commentaryWebSocketHandler,
                "/ws/commentary"
        ).setAllowedOrigins(allowedOrigins);
    }
}
