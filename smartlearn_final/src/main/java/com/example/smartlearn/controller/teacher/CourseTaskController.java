package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.dto.request.QuizAdvancedRequest;
import com.example.smartlearn.dto.response.QuizResponse;
import com.example.smartlearn.dto.response.QuizPreviewResponse;
import com.example.smartlearn.service.teacher.QuizAdvancedService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 课程任务相关API控制器
 * 提供智能组卷预览等功能
 */
@RestController
@RequestMapping("/api/course-task")
public class CourseTaskController {

    @Autowired
    private QuizAdvancedService quizAdvancedService;

    /**
     * 智能组卷预览
     * 根据配置预览生成的试卷结构（不真正创建）
     * POST /api/course-task/quiz/intelligent-preview
     */
    @PostMapping("/quiz/intelligent-preview")
    public ResponseEntity<?> previewIntelligentQuiz(
            @RequestBody QuizAdvancedRequest.AutoGenerateQuizRequest request,
            @RequestParam(required = false) Long teacherId) {
        try {
            // 如果没有提供 teacherId，返回错误
            if (teacherId == null) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "缺少 teacherId 参数"));
            }

            // 调用智能组卷服务进行预览
            QuizPreviewResponse preview = quizAdvancedService.previewIntelligentQuiz(request, teacherId);
            
            return ResponseEntity.ok(preview);
        } catch (IllegalArgumentException e) {
            // 参数错误或业务逻辑错误
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            System.err.println("智能预览失败: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500)
                .body(Map.of("error", "智能预览失败: " + e.getMessage()));
        }
    }

    /**
     * 智能组卷（一键生成）
     * 根据配置直接生成完整试卷
     * POST /api/course-task/quiz/intelligent-generate
     */
    @PostMapping("/quiz/intelligent-generate")
    public ResponseEntity<?> generateIntelligentQuiz(
            @RequestBody QuizAdvancedRequest.AutoGenerateQuizRequest request,
            @RequestParam Long teacherId) {
        try {
            QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, teacherId);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        } catch (com.example.smartlearn.exception.ResourceNotFoundException e) {
            return ResponseEntity.status(404)
                .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            System.err.println("智能组卷失败: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500)
                .body(Map.of("error", "智能组卷失败: " + e.getMessage()));
        }
    }
}

