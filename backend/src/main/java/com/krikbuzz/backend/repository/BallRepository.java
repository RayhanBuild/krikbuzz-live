
package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.model.Ball;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface BallRepository extends MongoRepository<Ball, String> {

    // Get all balls of a match in sequence order
    List<Ball> findByMatchIdOrderBySeqAsc(String matchId);

    // Get balls after a particular sequence number
    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
            String matchId,
            long seq
    );

    // Get the latest ball of a match
    Optional<Ball> findFirstByMatchIdOrderBySeqDesc(String matchId);

    // Check whether a particular over has already started
    boolean existsByMatchIdAndInningsAndOverNumber(
            String matchId,
            int innings,
            int overNumber
    );

    // Get balls from a particular over
    List<Ball> findByMatchIdAndInningsAndOverNumber(
            String matchId,
            int innings,
            int overNumber
    );

    // Get a limited number of recent balls
    List<Ball> findByMatchIdOrderBySeqDesc(
            String matchId,
            Pageable pageable
    );
}
