
package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.model.Prediction;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PredictionRepository
        extends MongoRepository<Prediction, String> {

    boolean existsByMatchIdAndInningsAndOverAndUserId(
            String matchId,
            int innings,
            int over,
            String userId
    );

    List<Prediction> findByMatchIdAndInningsAndOver(
            String matchId,
            int innings,
            int over
    );

    List<Prediction> findByMatchId(String matchId);

    Optional<Prediction> findByMatchIdAndInningsAndOverAndUserId(
            String matchId,
            int innings,
            int over,
            String userId
    );

    List<Prediction> findByMatchIdAndInningsAndOverAndScoredFalse(
            String matchId,
            int innings,
            int over
    );
}
