package com.example.smartlearn.dto.response;

import java.util.List;

public class ScoreOverviewResponse {

    private List<QuizOverview> quizList;

    public List<QuizOverview> getQuizList() {
        return quizList;
    }

    public void setQuizList(List<QuizOverview> quizList) {
        this.quizList = quizList;
    }

    public static class QuizOverview {
        private Long quizId;
        private String quizName;
        private String quizTime;
        private Double totalScore;
        private List<CourseScore> courseScores;
        private Integer classRank;
        private Integer gradeRank;
        private String trend;

        public Long getQuizId() {
            return quizId;
        }

        public void setQuizId(Long quizId) {
            this.quizId = quizId;
        }

        public String getQuizName() {
            return quizName;
        }

        public void setQuizName(String quizName) {
            this.quizName = quizName;
        }

        public String getQuizTime() {
            return quizTime;
        }

        public void setQuizTime(String quizTime) {
            this.quizTime = quizTime;
        }

        public Double getTotalScore() {
            return totalScore;
        }

        public void setTotalScore(Double totalScore) {
            this.totalScore = totalScore;
        }

        public List<CourseScore> getCourseScores() {
            return courseScores;
        }

        public void setCourseScores(List<CourseScore> courseScores) {
            this.courseScores = courseScores;
        }

        public Integer getClassRank() {
            return classRank;
        }

        public void setClassRank(Integer classRank) {
            this.classRank = classRank;
        }

        public Integer getGradeRank() {
            return gradeRank;
        }

        public void setGradeRank(Integer gradeRank) {
            this.gradeRank = gradeRank;
        }

        public String getTrend() {
            return trend;
        }

        public void setTrend(String trend) {
            this.trend = trend;
        }
    }

    public static class CourseScore {
        private Long courseId;
        private String courseName;
        private Double score;
        private Double fullScore;

        public Long getCourseId() {
            return courseId;
        }

        public void setCourseId(Long courseId) {
            this.courseId = courseId;
        }

        public String getCourseName() {
            return courseName;
        }

        public void setCourseName(String courseName) {
            this.courseName = courseName;
        }

        public Double getScore() {
            return score;
        }

        public void setScore(Double score) {
            this.score = score;
        }

        public Double getFullScore() {
            return fullScore;
        }

        public void setFullScore(Double fullScore) {
            this.fullScore = fullScore;
        }
    }
}




















