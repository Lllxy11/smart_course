package com.example.smartlearn.dto.response;

import java.util.List;

/**
 * 批量教师自主批改响应
 */
public class BatchManualGradingResponse {
    
    private Integer totalSubmissions;
    private Integer successCount;
    private Integer failureCount;
    private List<GradingResult> results;
    private String remark;

    public Integer getTotalSubmissions() {
        return totalSubmissions;
    }

    public void setTotalSubmissions(Integer totalSubmissions) {
        this.totalSubmissions = totalSubmissions;
    }

    public Integer getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(Integer successCount) {
        this.successCount = successCount;
    }

    public Integer getFailureCount() {
        return failureCount;
    }

    public void setFailureCount(Integer failureCount) {
        this.failureCount = failureCount;
    }

    public List<GradingResult> getResults() {
        return results;
    }

    public void setResults(List<GradingResult> results) {
        this.results = results;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    /**
     * 单个提交的批改结果
     */
    public static class GradingResult {
        private Long submissionId;
        private Boolean success;
        private String errorMessage;
        private TeacherManualGradingResponse gradingResponse;

        public Long getSubmissionId() {
            return submissionId;
        }

        public void setSubmissionId(Long submissionId) {
            this.submissionId = submissionId;
        }

        public Boolean getSuccess() {
            return success;
        }

        public void setSuccess(Boolean success) {
            this.success = success;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public void setErrorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
        }

        public TeacherManualGradingResponse getGradingResponse() {
            return gradingResponse;
        }

        public void setGradingResponse(TeacherManualGradingResponse gradingResponse) {
            this.gradingResponse = gradingResponse;
        }
    }
}










