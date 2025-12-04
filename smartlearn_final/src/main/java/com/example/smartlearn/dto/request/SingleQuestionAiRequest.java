package com.example.smartlearn.dto.request;

import java.util.List;
import java.util.Map;

public class SingleQuestionAiRequest {
    private List<Map<String, Object>> scoringPoints;
    private Double maxScore;

    public List<Map<String, Object>> getScoringPoints() {
        return scoringPoints;
    }

    public void setScoringPoints(List<Map<String, Object>> scoringPoints) {
        this.scoringPoints = scoringPoints;
    }

    public Double getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(Double maxScore) {
        this.maxScore = maxScore;
    }
}















