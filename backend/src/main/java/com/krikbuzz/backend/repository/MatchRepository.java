package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.model.Match;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface MatchRepository extends MongoRepository<Match, String> {
}