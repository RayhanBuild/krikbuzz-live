
package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.model.Commentary;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CommentaryRepository
        extends MongoRepository<Commentary, String> {

    // Retrieve commentary in chronological ball sequence
    List<Commentary> findByMatchIdOrderBySeqAsc(String matchId);

    // Retrieve recent commentary
    List<Commentary> findTop50ByMatchIdOrderBySeqDesc(String matchId);

    // Retrieve commentary after a particular ball sequence
    List<Commentary> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
            String matchId,
            long seq
    );

    // Prevent duplicate commentary for the same ball
    boolean existsByMatchIdAndSeq(String matchId, long seq);
}
