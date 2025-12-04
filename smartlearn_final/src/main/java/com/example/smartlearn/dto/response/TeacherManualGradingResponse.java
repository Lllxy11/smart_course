package com.example.smartlearn.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 教师自主批改响应
 */
public class TeacherManualGradingResponse {
    
    private Boolean success = Boolean.TRUE;
    private String message;
    private Long submissionId;
    private Long teacherId;
    private BigDecimal totalGrade;
    private String overallFeedback;
    private LocalDateTime gradedAt;
    private Integer gradedQuestionCount;
    private List<QuestionGradingResult> questionResults;
    private String remark;

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(Boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(Long submissionId) {
        this.submissionId = submissionId;
    }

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

    public LocalDateTime getGradedAt() {
        return gradedAt;
    }

    public void setGradedAt(LocalDateTime gradedAt) {
        this.gradedAt = gradedAt;
    }

    public Integer getGradedQuestionCount() {
        return gradedQuestionCount;
    }

    public void setGradedQuestionCount(Integer gradedQuestionCount) {
        this.gradedQuestionCount = gradedQuestionCount;
    }

    public List<QuestionGradingResult> getQuestionResults() {
        return questionResults;
    }

    public void setQuestionResults(List<QuestionGradingResult> questionResults) {
        this.questionResults = questionResults;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    /**
     * 题目批改结果
     */
    public static class QuestionGradingResult {
        private Long questionId;
        private Long studentAnswerId;
        /**
         * 题目标题/题干
         */
        private String questionTitle;
        /**
         * 题目类型
         */
        private String questionType;
        /**
         * 学生答案内容
         */
        private String studentAnswer;
        /**
         * 题目总分（满分）
         */
        private BigDecimal maxScore;
        /**
         * 该题得分
         */
        private BigDecimal score;
        /**
         * 批改反馈
         */
        private String feedback;
        /**
         * 是否正确（用于客观题）
         */
        private Boolean isCorrect;
        /**
         * 批改是否成功
         */
        private Boolean success;
        /**
         * 错误信息
         */
        private String errorMessage;

        public Long getQuestionId() {
            return questionId;
        }

        public void setQuestionId(Long questionId) {
            this.questionId = questionId;
        }

        public Long getStudentAnswerId() {
            return studentAnswerId;
        }

        public void setStudentAnswerId(Long studentAnswerId) {
            this.studentAnswerId = studentAnswerId;
        }

        public String getQuestionTitle() {
            return questionTitle;
        }

        public void setQuestionTitle(String questionTitle) {
            this.questionTitle = questionTitle;
        }

        public String getQuestionType() {
            return questionType;
        }

        public void setQuestionType(String questionType) {
            this.questionType = questionType;
        }

        public String getStudentAnswer() {
            return studentAnswer;
        }

        public void setStudentAnswer(String studentAnswer) {
            this.studentAnswer = studentAnswer;
        }

        public BigDecimal getMaxScore() {
            return maxScore;
        }

        public void setMaxScore(BigDecimal maxScore) {
            this.maxScore = maxScore;
        }

        public BigDecimal getScore() {
            return score;
        }

        public void setScore(BigDecimal score) {
            this.score = score;
        }

        public String getFeedback() {
            return feedback;
        }

        public void setFeedback(String feedback) {
            this.feedback = feedback;
        }

        public Boolean getIsCorrect() {
            return isCorrect;
        }

        public void setIsCorrect(Boolean isCorrect) {
            this.isCorrect = isCorrect;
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
    }
}


