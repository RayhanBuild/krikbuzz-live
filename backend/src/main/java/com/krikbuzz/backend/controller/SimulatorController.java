
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.model.Ball;
import com.krikbuzz.backend.simulator.LiveMatchSimulator;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches")
@CrossOrigin(origins = "http://localhost:5173")
public class SimulatorController {

    private final LiveMatchSimulator simulator;

    public SimulatorController(LiveMatchSimulator simulator) {
        this.simulator = simulator;
    }

    @PostMapping("/{matchId}/simulate")
    public Ball simulateBall(@PathVariable String matchId) {
        return simulator.simulateOneBall(matchId);
    }
}
