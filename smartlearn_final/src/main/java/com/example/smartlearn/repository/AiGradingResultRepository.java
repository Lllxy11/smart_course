package com.example.smartlearn.repository;

import com.example.smartlearn.model.AiGradingResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AiGradingResultRepository extends JpaRepository<AiGradingResult, Long> {

    /**
     * 根据 submission_id 查询 AI 评分结果，按创建时间升序排列
     * 使用明确的查询，避免 left join 导致的问题
     */
    @Query("SELECT agr FROM AiGradingResult agr WHERE agr.submission.id = :submissionId ORDER BY agr.createdAt ASC")
    List<AiGradingResult> findBySubmissionIdOrderByCreatedAtAsc(@Param("submissionId") Long submissionId);
    
    /**
     * 根据 submission_id 查询 AI 评分结果，按创建时间降序排列
     */
    @Query("SELECT agr FROM AiGradingResult agr WHERE agr.submission.id = :submissionId ORDER BY agr.createdAt DESC")
    List<AiGradingResult> findBySubmissionIdOrderByCreatedAtDesc(@Param("submissionId") Long submissionId);
}
















