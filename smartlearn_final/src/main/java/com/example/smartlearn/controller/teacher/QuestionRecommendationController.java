package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.model.Question;
import com.example.smartlearn.service.teacher.QuestionRecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 题目推荐Controller
 * 提供智能推荐题目相关的API
 */
@RestController
@RequestMapping("/api/teacher/question-recommendations")
public class QuestionRecommendationController {

    @Autowired
    private QuestionRecommendationService questionRecommendationService;

    /**
     * 智能推荐题目
     * @param courseId 课程ID
     * @param teacherId 教师ID
     * @param count 推荐数量（默认10）
     * @param recommendationType 推荐类型：HIGH_FREQUENCY（高频考点）、ERROR_PRONE（易错题目）
     */
    @GetMapping
    public ResponseEntity<List<Question>> recommendQuestions(
            @RequestParam Long courseId,
            @RequestParam Long teacherId,
            @RequestParam(required = false, defaultValue = "10") Integer count,
            @RequestParam(required = false, defaultValue = "HIGH_FREQUENCY") String recommendationType) {
        List<Question> recommendations = 
                questionRecommendationService.recommendQuestions(courseId, teacherId, count, recommendationType);
        return ResponseEntity.ok(recommendations);
    }
}

