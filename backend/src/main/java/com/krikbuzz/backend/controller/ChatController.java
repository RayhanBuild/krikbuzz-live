
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.dto.ChatMessageRequest;
import com.krikbuzz.backend.model.ChatMessage;
import com.krikbuzz.backend.model.User;
import com.krikbuzz.backend.service.ChatService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches/{matchId}/chat")
@CrossOrigin(origins = "http://localhost:5173")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    // Send a chat message
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChatMessage sendMessage(
            @PathVariable String matchId,
            @Valid @RequestBody ChatMessageRequest request,
            @AuthenticationPrincipal User user) {

        return chatService.sendMessage(
                matchId,
                request,
                user
        );
    }

    // Get latest 50 chat messages
    @GetMapping
    public List<ChatMessage> getChatHistory(
            @PathVariable String matchId,
            @AuthenticationPrincipal User user) {

        if (user == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        return chatService.getChatHistory(matchId);
    }
}
