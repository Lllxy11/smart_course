package com.example.smartlearn.dto.response;

import java.util.List;

public class SingleQuestionAiResponse {
    private Long studentAnswerId;
    private Long questionId;
    private Double score;
    private Boolean isCorrect;
    private String feedback;
    private List<PointScore> pointScores;

    public Long getStudentAnswerId() {
        return studentAnswerId;
    }

    public void setStudentAnswerId(Long studentAnswerId) {
        this.studentAnswerId = studentAnswerId;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(Long questionId) {
        this.questionId = questionId;
    }

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public Boolean getCorrect() {
        return isCorrect;
    }

    public void setCorrect(Boolean correct) {
        isCorrect = correct;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public List<PointScore> getPointScores() {
        return pointScores;
    }

    public void setPointScores(List<PointScore> pointScores) {
        this.pointScores = pointScores;
    }

    public static class PointScore {
        private String point;
        private Double score;

        public String getPoint() {
            return point;
        }

        public void setPoint(String point) {
            this.point = point;
        }

        public Double getScore() {
            return score;
        }

        public void setScore(Double score) {
            this.score = score;
        }
    }
}















