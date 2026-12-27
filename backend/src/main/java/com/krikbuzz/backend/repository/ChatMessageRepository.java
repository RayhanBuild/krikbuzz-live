
package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.model.ChatMessage;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ChatMessageRepository
        extends MongoRepository<ChatMessage, String> {

    List<ChatMessage> findTop50ByMatchIdOrderByCreatedAtDesc(
            String matchId
    );
}
