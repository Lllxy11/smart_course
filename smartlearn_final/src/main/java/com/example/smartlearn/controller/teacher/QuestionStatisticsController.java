package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.service.teacher.QuestionStatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 题目统计Controller
 * 提供题目使用统计相关的API
 */
@RestController
@RequestMapping("/api/teacher/question-statistics")
public class QuestionStatisticsController {

    @Autowired
    private QuestionStatisticsService questionStatisticsService;

    /**
     * 获取题目使用统计信息
     */
    @GetMapping("/{questionId}")
    public ResponseEntity<QuestionStatisticsService.QuestionStatisticsResponse> getQuestionStatistics(
            @PathVariable Long questionId,
            @RequestParam Long teacherId) {
        QuestionStatisticsService.QuestionStatisticsResponse response = 
                questionStatisticsService.getQuestionStatistics(questionId, teacherId);
        return ResponseEntity.ok(response);
    }
}

