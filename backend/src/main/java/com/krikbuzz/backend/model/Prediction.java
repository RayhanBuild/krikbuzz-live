
package com.krikbuzz.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "predictions")
@CompoundIndex(
        name = "unique_user_over_prediction",
        def = "{'matchId': 1, 'innings': 1, 'over': 1, 'userId': 1}",
        unique = true
)
public class Prediction {

    @Id
    private String id;

    private String matchId;
    private String userId;
    private String userName;

    private int innings;
    private int over;

    private String bucket;

    private int points;
    private boolean scored;
    private Integer actualRuns;

    private Instant createdAt;

    public Prediction() {
        this.createdAt = Instant.now();
        this.points = 0;
        this.scored = false;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getMatchId() {
        return matchId;
    }

    public void setMatchId(String matchId) {
        this.matchId = matchId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public int getInnings() {
        return innings;
    }

    public void setInnings(int innings) {
        this.innings = innings;
    }

    public int getOver() {
        return over;
    }

    public void setOver(int over) {
        this.over = over;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        this.points = points;
    }

    public boolean isScored() {
        return scored;
    }

    public void setScored(boolean scored) {
        this.scored = scored;
    }

    public Integer getActualRuns() {
        return actualRuns;
    }

    public void setActualRuns(Integer actualRuns) {
        this.actualRuns = actualRuns;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
