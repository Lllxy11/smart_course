package com.example.smartlearn.dto.request;

import lombok.Data;

import java.math.BigDecimal;

/**
 * Request body for reviewing already graded quiz short-answer questions.
 */
@Data
public class ReviewShortAnswerRequest {
    private Long submissionId;
    private Long questionId;
    private BigDecimal newScore;
    private Long reviewerId;
    private String reviewComment;
    private String reviewReason;
}

