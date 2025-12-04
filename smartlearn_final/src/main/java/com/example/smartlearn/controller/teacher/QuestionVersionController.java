package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.service.teacher.QuestionBankService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 题目版本管理Controller
 * 提供题目版本历史相关的API
 */
@RestController
@RequestMapping("/api/teacher/question-versions")
public class QuestionVersionController {

    @Autowired
    private QuestionBankService questionBankService;

    /**
     * 获取题目的版本历史
     */
    @GetMapping("/{questionId}")
    public ResponseEntity<List<QuestionBankService.QuestionVersionResponse>> getQuestionVersions(
            @PathVariable Long questionId,
            @RequestParam Long teacherId) {
        List<QuestionBankService.QuestionVersionResponse> versions = 
                questionBankService.getQuestionVersions(questionId, teacherId);
        return ResponseEntity.ok(versions);
    }
}

