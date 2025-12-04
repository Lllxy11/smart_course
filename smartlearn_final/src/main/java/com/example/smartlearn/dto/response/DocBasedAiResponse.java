package com.example.smartlearn.dto.response;

import java.util.List;

public class DocBasedAiResponse {
    private Long taskId;
    private int analyzedSubmissions;
    private int parsedQuestions;
    private int gradedQuestions;
    private List<String> summaries;
    private List<String> parsingFailures;
    private List<String> gradingFailures;

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public int getAnalyzedSubmissions() {
        return analyzedSubmissions;
    }

    public void setAnalyzedSubmissions(int analyzedSubmissions) {
        this.analyzedSubmissions = analyzedSubmissions;
    }

    public int getParsedQuestions() {
        return parsedQuestions;
    }

    public void setParsedQuestions(int parsedQuestions) {
        this.parsedQuestions = parsedQuestions;
    }

    public int getGradedQuestions() {
        return gradedQuestions;
    }

    public void setGradedQuestions(int gradedQuestions) {
        this.gradedQuestions = gradedQuestions;
    }

    public List<String> getSummaries() {
        return summaries;
    }

    public void setSummaries(List<String> summaries) {
        this.summaries = summaries;
    }

    public List<String> getParsingFailures() {
        return parsingFailures;
    }

    public void setParsingFailures(List<String> parsingFailures) {
        this.parsingFailures = parsingFailures;
    }

    public List<String> getGradingFailures() {
        return gradingFailures;
    }

    public void setGradingFailures(List<String> gradingFailures) {
        this.gradingFailures = gradingFailures;
    }
}



