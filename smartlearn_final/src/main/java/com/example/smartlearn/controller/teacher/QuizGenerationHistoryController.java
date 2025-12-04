package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.dto.response.QuizGenerationHistoryResponse;
import com.example.smartlearn.service.teacher.QuizGenerationHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 组卷历史记录Controller
 * 提供组卷历史查询相关的API
 */
@RestController
@RequestMapping("/api/teacher/quiz-generation-history")
public class QuizGenerationHistoryController {

    @Autowired
    private QuizGenerationHistoryService quizGenerationHistoryService;

    /**
     * 获取组卷历史
     */
    @GetMapping
    public ResponseEntity<Page<QuizGenerationHistoryResponse>> getGenerationHistory(
            @RequestParam Long teacherId,
            @RequestParam(required = false) Long courseId,
            Pageable pageable) {
        Page<QuizGenerationHistoryResponse> history = 
                quizGenerationHistoryService.getGenerationHistory(teacherId, courseId, pageable);
        return ResponseEntity.ok(history);
    }

    /**
     * 根据模板ID获取使用该模板的组卷历史
     */
    @GetMapping("/by-template/{templateId}")
    public ResponseEntity<java.util.List<QuizGenerationHistoryResponse>> getHistoryByTemplate(
            @PathVariable Long templateId,
            @RequestParam Long teacherId) {
        java.util.List<QuizGenerationHistoryResponse> history = 
                quizGenerationHistoryService.getHistoryByTemplate(templateId, teacherId);
        return ResponseEntity.ok(history);
    }
}

