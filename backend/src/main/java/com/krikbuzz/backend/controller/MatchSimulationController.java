
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.model.Match;
import com.krikbuzz.backend.service.MatchSimulationService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/matches/{matchId}/simulation")
@CrossOrigin(origins = "http://localhost:5173")
public class MatchSimulationController {

    private final MatchSimulationService simulationService;

    public MatchSimulationController(
            MatchSimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @PostMapping("/start")
    public Match startSimulation(@PathVariable String matchId) {
        return execute(() ->
                simulationService.startSimulation(matchId));
    }

    @PostMapping("/pause")
    public Match pauseSimulation(@PathVariable String matchId) {
        return execute(() ->
                simulationService.pauseSimulation(matchId));
    }

    @PostMapping("/resume")
    public Match resumeSimulation(@PathVariable String matchId) {
        return execute(() ->
                simulationService.resumeSimulation(matchId));
    }

    @PostMapping("/stop")
    public Match stopSimulation(@PathVariable String matchId) {
        return execute(() ->
                simulationService.stopSimulation(matchId));
    }

    private Match execute(SimulationAction action) {
        try {
            return action.execute();
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    e.getMessage()
            );
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    @FunctionalInterface
    private interface SimulationAction {
        Match execute();
    }
}
