
package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.ChatMessageRequest;
import com.krikbuzz.backend.model.ChatMessage;
import com.krikbuzz.backend.model.Match;
import com.krikbuzz.backend.model.Role;
import com.krikbuzz.backend.model.User;
import com.krikbuzz.backend.repository.ChatMessageRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.websocket.ChatWebSocketHandler;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;

@Service
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final MatchRepository matchRepository;
    private final ChatModerationService moderationService;
    private final ChatWebSocketHandler chatWebSocketHandler;

    public ChatService(
            ChatMessageRepository chatMessageRepository,
            MatchRepository matchRepository,
            ChatModerationService moderationService,
            ChatWebSocketHandler chatWebSocketHandler) {

        this.chatMessageRepository = chatMessageRepository;
        this.matchRepository = matchRepository;
        this.moderationService = moderationService;
        this.chatWebSocketHandler = chatWebSocketHandler;
    }

    public ChatMessage sendMessage(
            String matchId,
            ChatMessageRequest request,
            User user) {

        if (user == null || user.getRole() != Role.FAN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only authenticated fans can send messages"
            );
        }

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Match not found"
                        )
                );

        String message = request.getMessage().trim();

        if (message.isEmpty() || message.length() > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message must contain 1 to 500 characters"
            );
        }

        boolean allowed =
                moderationService.isMessageAllowed(message);

        if (!allowed) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Your message was rejected by AI moderation"
            );
        }

        ChatMessage chatMessage = new ChatMessage(
                match.getId(),
                user.getId(),
                user.getName(),
                message
        );

        // Save approved message first
        ChatMessage savedMessage =
                chatMessageRepository.save(chatMessage);

        // Broadcast only after successful database save
        chatWebSocketHandler.broadcastMessage(savedMessage);

        return savedMessage;
    }

    public List<ChatMessage> getChatHistory(String matchId) {

        matchRepository.findById(matchId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Match not found"
                        )
                );

        List<ChatMessage> messages =
                chatMessageRepository
                        .findTop50ByMatchIdOrderByCreatedAtDesc(matchId);

        Collections.reverse(messages);

        return messages;
    }
}
