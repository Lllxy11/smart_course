package com.example.smartlearn.dto.request;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 教师自主批改请求
 */
public class TeacherManualGradingRequest {
    
    /**
     * 批改人ID（教师ID）
     */
    private Long teacherId;
    
    /**
     * 总体批改信息（可选）
     */
    private BigDecimal totalGrade;
    private String overallFeedback;
    
    /**
     * 按题目批改信息
     * 格式：List<Map>，每个 Map 包含：
     *   - questionId: Long (题目ID)
     *   - score: BigDecimal (该题得分)
     *   - feedback: String (可选，针对该题的评语)
     *   - isCorrect: Boolean (可选，用于客观题)
     */
    private List<Map<String, Object>> questionGradings;
    
    /**
     * 是否应用到提交记录（默认true）
     */
    private Boolean applyToSubmission = Boolean.TRUE;
    
    /**
     * 批改备注（可选）
     */
    private String remark;

    public Long getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(Long teacherId) {
        this.teacherId = teacherId;
    }

    public BigDecimal getTotalGrade() {
        return totalGrade;
    }

    public void setTotalGrade(BigDecimal totalGrade) {
        this.totalGrade = totalGrade;
    }

    public String getOverallFeedback() {
        return overallFeedback;
    }

    public void setOverallFeedback(String overallFeedback) {
        this.overallFeedback = overallFeedback;
    }

    public List<Map<String, Object>> getQuestionGradings() {
        return questionGradings;
    }

    public void setQuestionGradings(List<Map<String, Object>> questionGradings) {
        this.questionGradings = questionGradings;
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










