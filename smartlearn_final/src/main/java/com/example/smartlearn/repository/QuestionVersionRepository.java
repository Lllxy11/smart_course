package com.example.smartlearn.repository;

import com.example.smartlearn.model.QuestionVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 题目版本管理Repository
 */
@Repository
public interface QuestionVersionRepository extends JpaRepository<QuestionVersion, Long> {

    /**
     * 根据题目ID查找所有版本，按版本号降序排列
     */
    @Query("SELECT qv FROM QuestionVersion qv WHERE qv.question.id = :questionId ORDER BY qv.versionNumber DESC")
    List<QuestionVersion> findByQuestionIdOrderByVersionNumberDesc(@Param("questionId") Long questionId);

    /**
     * 根据题目ID查找最新版本
     */
    @Query("SELECT qv FROM QuestionVersion qv WHERE qv.question.id = :questionId ORDER BY qv.versionNumber DESC")
    Optional<QuestionVersion> findLatestByQuestionId(@Param("questionId") Long questionId);

    /**
     * 根据题目ID和版本号查找版本
     */
    Optional<QuestionVersion> findByQuestionIdAndVersionNumber(Long questionId, Integer versionNumber);

    /**
     * 获取题目的最大版本号
     */
    @Query("SELECT COALESCE(MAX(qv.versionNumber), 0) FROM QuestionVersion qv WHERE qv.question.id = :questionId")
    Integer findMaxVersionNumberByQuestionId(@Param("questionId") Long questionId);
}

