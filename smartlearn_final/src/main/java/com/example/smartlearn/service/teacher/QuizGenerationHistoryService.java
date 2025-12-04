package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.response.QuizGenerationHistoryResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.QuizGenerationHistory;
import com.example.smartlearn.repository.QuizGenerationHistoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 组卷历史记录服务
 * 提供组卷历史的查询和管理功能
 */
@Service
@Transactional(readOnly = true)
public class QuizGenerationHistoryService {

    @Autowired
    private QuizGenerationHistoryRepository quizGenerationHistoryRepository;

    /**
     * 获取组卷历史
     */
    public Page<QuizGenerationHistoryResponse> getGenerationHistory(
            Long teacherId, Long courseId, Pageable pageable) {
        Page<QuizGenerationHistory> history;
        if (courseId != null) {
            history = quizGenerationHistoryRepository
                    .findByTeacherTeacherIdAndCourseCourseIdOrderByGeneratedAtDesc(
                            teacherId, courseId, pageable);
        } else {
            history = quizGenerationHistoryRepository
                    .findByTeacherTeacherIdOrderByGeneratedAtDesc(teacherId, pageable);
        }
        return history.map(QuizGenerationHistoryResponse::new);
    }

    /**
     * 根据模板ID获取使用该模板的组卷历史
     */
    public List<QuizGenerationHistoryResponse> getHistoryByTemplate(Long templateId, Long teacherId) {
        // 直接查询使用该模板的历史记录
        List<QuizGenerationHistory> histories = 
                quizGenerationHistoryRepository.findByTemplateIdOrderByGeneratedAtDesc(templateId);
        
        if (histories.isEmpty()) {
            throw new ResourceNotFoundException("模板不存在或没有使用记录");
        }
        
        // 验证权限：检查第一条记录的模板的教师ID
        QuizGenerationHistory firstHistory = histories.get(0);
        if (firstHistory.getTemplate() == null) {
            throw new ResourceNotFoundException("模板不存在");
        }
        
        if (!firstHistory.getTemplate().getTeacher().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限查看此模板的历史记录");
        }
        
        return histories.stream()
                .map(QuizGenerationHistoryResponse::new)
                .collect(Collectors.toList());
    }
}

