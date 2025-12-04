package com.example.smartlearn.dto.request;

import java.util.List;
import java.util.Map;

/**
 * 批量教师自主批改请求
 */
public class BatchManualGradingRequest {
    
    /**
     * 批改人ID（教师ID）
     */
    private Long teacherId;
    
    /**
     * 要批改的提交ID列表
     */
    private List<Long> submissionIds;
    
    /**
     * 批量批改配置
     * 格式：List<Map>，每个 Map 包含：
     *   - submissionId: Long (提交ID)
     *   - totalGrade: BigDecimal (可选，总分)
     *   - overallFeedback: String (可选，总体评语)
     *   - questionGradings: List<Map> (可选，按题目批改信息)
     */
    private List<Map<String, Object>> gradingConfigs;
    
    /**
     * 是否应用到提交记录（默认true）
     */
    private Boolean applyToSubmission = Boolean.TRUE;
    
    /**
     * 批量批改备注（可选）
     */
    private String remark;

    public Long getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(Long teacherId) {
        this.teacherId = teacherId;
    }

    public List<Long> getSubmissionIds() {
        return submissionIds;
    }

    public void setSubmissionIds(List<Long> submissionIds) {
        this.submissionIds = submissionIds;
    }

    public List<Map<String, Object>> getGradingConfigs() {
        return gradingConfigs;
    }

    public void setGradingConfigs(List<Map<String, Object>> gradingConfigs) {
        this.gradingConfigs = gradingConfigs;
    }

    public Boolean getApplyToSubmission() {
        return applyToSubmission;
    }

    public void setApplyToSubmission(Boolean applyToSubmission) {
        this.applyToSubmission = applyToSubmission;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}

