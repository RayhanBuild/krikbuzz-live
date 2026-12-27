
package com.krikbuzz.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "matches")
public class Match {

    @Id
    private String id;

    private String team1;
    private String team2;
    private String venue;
    private String status;

    private int team1Runs;
    private int team1Wickets;
    private int team1Overs;

    private int team2Runs;
    private int team2Wickets;
    private int team2Overs;

    private int team1LegalBalls;
    private int team2LegalBalls;

    private Instant createdAt;

    // Match format
    private String matchType = "ODI";

    // Automatic ODI simulation
    private int currentInnings = 1;
    private String simulationStatus = "STOPPED";
    private int target;
    private String winner;
    private String result;

    public Match() {
        this.createdAt = Instant.now();
    }

    // ID
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    // Teams
    public String getTeam1() {
        return team1;
    }

    public void setTeam1(String team1) {
        this.team1 = team1;
    }

    public String getTeam2() {
        return team2;
    }

    public void setTeam2(String team2) {
        this.team2 = team2;
    }

    // Venue
    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    // Match status
    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    // Team 1 score
    public int getTeam1Runs() {
        return team1Runs;
    }

    public void setTeam1Runs(int team1Runs) {
        this.team1Runs = team1Runs;
    }

    public int getTeam1Wickets() {
        return team1Wickets;
    }

    public void setTeam1Wickets(int team1Wickets) {
        this.team1Wickets = team1Wickets;
    }

    public int getTeam1Overs() {
        return team1Overs;
    }

    public void setTeam1Overs(int team1Overs) {
        this.team1Overs = team1Overs;
    }

    // Team 2 score
    public int getTeam2Runs() {
        return team2Runs;
    }

    public void setTeam2Runs(int team2Runs) {
        this.team2Runs = team2Runs;
    }

    public int getTeam2Wickets() {
        return team2Wickets;
    }

    public void setTeam2Wickets(int team2Wickets) {
        this.team2Wickets = team2Wickets;
    }

    public int getTeam2Overs() {
        return team2Overs;
    }

    public void setTeam2Overs(int team2Overs) {
        this.team2Overs = team2Overs;
    }

    // Legal balls
    public int getTeam1LegalBalls() {
        return team1LegalBalls;
    }

    public void setTeam1LegalBalls(int team1LegalBalls) {
        this.team1LegalBalls = team1LegalBalls;
    }

    public int getTeam2LegalBalls() {
        return team2LegalBalls;
    }

    public void setTeam2LegalBalls(int team2LegalBalls) {
        this.team2LegalBalls = team2LegalBalls;
    }

    // Creation time
    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    // Match type
    public String getMatchType() {
        return matchType;
    }

    public void setMatchType(String matchType) {
        this.matchType = matchType;
    }

    // Current innings
    public int getCurrentInnings() {
        return currentInnings;
    }

    public void setCurrentInnings(int currentInnings) {
        this.currentInnings = currentInnings;
    }

    // Simulation status
    public String getSimulationStatus() {
        return simulationStatus;
    }

    public void setSimulationStatus(String simulationStatus) {
        this.simulationStatus = simulationStatus;
    }

    // Target
    public int getTarget() {
        return target;
    }

    public void setTarget(int target) {
        this.target = target;
    }

    // Winner
    public String getWinner() {
        return winner;
    }

    public void setWinner(String winner) {
        this.winner = winner;
    }

    // Result
    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }
}
