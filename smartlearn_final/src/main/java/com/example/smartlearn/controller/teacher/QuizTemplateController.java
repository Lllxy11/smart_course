package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.dto.request.QuizTemplateRequest;
import com.example.smartlearn.dto.response.QuizResponse;
import com.example.smartlearn.dto.response.QuizTemplateResponse;
import com.example.smartlearn.service.teacher.QuizTemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 组卷模板Controller
 * 提供组卷模板相关的API
 */
@RestController
@RequestMapping("/api/teacher/quiz-templates")
public class QuizTemplateController {

    @Autowired
    private QuizTemplateService quizTemplateService;

    /**
     * 保存组卷模板
     */
    @PostMapping
    public ResponseEntity<QuizTemplateResponse> saveTemplate(
            @RequestBody QuizTemplateRequest request,
            @RequestParam Long teacherId) {
        QuizTemplateResponse response = quizTemplateService.saveTemplate(request, teacherId);
        return ResponseEntity.ok(response);
    }

    /**
     * 应用模板组卷
     */
    @PostMapping("/{templateId}/apply")
    public ResponseEntity<QuizResponse> applyTemplate(
            @PathVariable Long templateId,
            @RequestParam Long teacherId,
            @RequestParam(required = false) String quizTitle) {
        QuizResponse response = quizTemplateService.applyTemplate(templateId, teacherId, quizTitle);
        return ResponseEntity.ok(response);
    }

    /**
     * 获取模板列表
     */
    @GetMapping
    public ResponseEntity<List<QuizTemplateResponse>> getTemplates(
            @RequestParam Long teacherId,
            @RequestParam(required = false) Long courseId) {
        List<QuizTemplateResponse> templates = quizTemplateService.getTemplates(teacherId, courseId);
        return ResponseEntity.ok(templates);
    }

    /**
     * 获取热门模板
     */
    @GetMapping("/popular")
    public ResponseEntity<List<QuizTemplateResponse>> getPopularTemplates(
            @RequestParam Long teacherId) {
        List<QuizTemplateResponse> templates = quizTemplateService.getPopularTemplates(teacherId);
        return ResponseEntity.ok(templates);
    }

    /**
     * 删除模板
     */
    @DeleteMapping("/{templateId}")
    public ResponseEntity<Void> deleteTemplate(
            @PathVariable Long templateId,
            @RequestParam Long teacherId) {
        quizTemplateService.deleteTemplate(templateId, teacherId);
        return ResponseEntity.ok().build();
    }
}

