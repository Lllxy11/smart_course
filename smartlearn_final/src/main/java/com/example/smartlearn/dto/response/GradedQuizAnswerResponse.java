package com.example.smartlearn.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response payload representing a graded quiz short-answer entry.
 */
@Data
public class GradedQuizAnswerResponse {
    private Long answerId;
    private Long submissionId;
    private Long questionId;
    private String questionTitle;
    private String questionType;
    private Long studentId;
    private String studentName;
    private String studentAnswer;
    private BigDecimal score;
    private BigDecimal originalScore;
    private LocalDateTime submittedAt;
    private Boolean isReviewed;
    private Long reviewerId;
    private LocalDateTime reviewedAt;
    private String reviewComment;
    private String reviewReason;
}

