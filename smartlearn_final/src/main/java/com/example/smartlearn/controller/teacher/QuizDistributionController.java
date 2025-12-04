package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.dto.response.QuizDistributionResponse;
import com.example.smartlearn.service.teacher.QuizDistributionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 组卷分布统计Controller
 * 提供难度分布、知识点分布、题型分布的可视化数据
 */
@RestController
@RequestMapping("/api/teacher/quiz-distribution")
public class QuizDistributionController {

    @Autowired
    private QuizDistributionService quizDistributionService;

    /**
     * 获取试卷的难度分布统计
     */
    @GetMapping("/{quizId}")
    public ResponseEntity<QuizDistributionResponse> getQuizDistribution(
            @PathVariable Long quizId,
            @RequestParam Long teacherId) {
        QuizDistributionResponse response = 
                quizDistributionService.getQuizDistribution(quizId, teacherId);
        return ResponseEntity.ok(response);
    }
}

