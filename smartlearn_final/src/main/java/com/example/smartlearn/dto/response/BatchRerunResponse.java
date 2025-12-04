package com.example.smartlearn.dto.response;

import java.util.ArrayList;
import java.util.List;

/**
 * 批量题目重跑响应
 */
public class BatchRerunResponse {
    private Long taskId;
    private Integer totalTargets;      // 目标题目总数
    private Integer rerunCount;        // 成功重跑数量
    private Integer failureCount;       // 失败数量
    private List<FailureInfo> failures; // 失败详情
    
    public BatchRerunResponse() {
        this.rerunCount = 0;
        this.failureCount = 0;
        this.failures = new ArrayList<>();
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public Integer getTotalTargets() {
        return totalTargets;
    }

    public void setTotalTargets(Integer totalTargets) {
        this.totalTargets = totalTargets;
    }

    public Integer getRerunCount() {
        return rerunCount;
    }

    public void setRerunCount(Integer rerunCount) {
        this.rerunCount = rerunCount;
    }

    public Integer getFailureCount() {
        return failureCount;
    }

    public void setFailureCount(Integer failureCount) {
        this.failureCount = failureCount;
    }

    public List<FailureInfo> getFailures() {
        return failures;
    }

    public void setFailures(List<FailureInfo> failures) {
        this.failures = failures;
    }
    
    public void addFailure(Long studentAnswerId, String errorMessage) {
        if (failures == null) {
            failures = new ArrayList<>();
        }
        FailureInfo failure = new FailureInfo();
        failure.setStudentAnswerId(studentAnswerId);
        failure.setErrorMessage(errorMessage);
        failures.add(failure);
        failureCount = failures.size();
    }
    
    public static class FailureInfo {
        private Long studentAnswerId;
        private String errorMessage;

        public Long getStudentAnswerId() {
            return studentAnswerId;
        }

        public void setStudentAnswerId(Long studentAnswerId) {
            this.studentAnswerId = studentAnswerId;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public void setErrorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
        }
    }
}














