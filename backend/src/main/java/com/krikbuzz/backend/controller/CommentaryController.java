
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.model.Commentary;
import com.krikbuzz.backend.repository.CommentaryRepository;
import com.krikbuzz.backend.repository.MatchRepository;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/api/matches")
@CrossOrigin(origins = "http://localhost:5173")
public class CommentaryController {

    private final CommentaryRepository commentaryRepository;
    private final MatchRepository matchRepository;

    public CommentaryController(
            CommentaryRepository commentaryRepository,
            MatchRepository matchRepository) {

        this.commentaryRepository = commentaryRepository;
        this.matchRepository = matchRepository;
    }

    @GetMapping("/{matchId}/commentary")
    public List<Commentary> getCommentary(
            @PathVariable String matchId,
            @RequestParam(required = false) Long since) {

        // Verify that the match exists
        if (!matchRepository.existsById(matchId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Match not found"
            );
        }

        // Validate sequence number
        if (since != null && since < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sequence number cannot be negative"
            );
        }

        // Fetch updates after a particular sequence number
        if (since != null) {
            return commentaryRepository
                    .findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                            matchId,
                            since
                    );
        }

        // Fetch the latest 50 entries
        List<Commentary> latest =
                commentaryRepository
                        .findTop50ByMatchIdOrderBySeqDesc(matchId);

        // Return them in chronological order
        Collections.reverse(latest);

        return latest;
    }
}
