package com.example.smartlearn.dto.response;

import java.util.ArrayList;
import java.util.List;

public class BatchQuestionAiResponse {
    private Long taskId;
    private int totalTargets;
    private int gradedCount;
    private List<FailedRecord> failures = new ArrayList<>();

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public int getTotalTargets() {
        return totalTargets;
    }

    public void setTotalTargets(int totalTargets) {
        this.totalTargets = totalTargets;
    }

    public int getGradedCount() {
        return gradedCount;
    }

    public void setGradedCount(int gradedCount) {
        this.gradedCount = gradedCount;
    }

    public List<FailedRecord> getFailures() {
        return failures;
    }

    public void setFailures(List<FailedRecord> failures) {
        this.failures = failures;
    }

    public void addFailure(Long studentAnswerId, String reason) {
        FailedRecord record = new FailedRecord();
        record.setStudentAnswerId(studentAnswerId);
        record.setReason(reason);
        failures.add(record);
    }

    public static class FailedRecord {
        private Long studentAnswerId;
        private String reason;

        public Long getStudentAnswerId() {
            return studentAnswerId;
        }

        public void setStudentAnswerId(Long studentAnswerId) {
            this.studentAnswerId = studentAnswerId;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}















