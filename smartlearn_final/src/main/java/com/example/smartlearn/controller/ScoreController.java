package com.example.smartlearn.controller;

import com.example.smartlearn.dto.response.ScoreOverviewResponse;
import com.example.smartlearn.service.ScoreOverviewService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/score")
public class ScoreController {

    private final ScoreOverviewService scoreOverviewService;

    public ScoreController(ScoreOverviewService scoreOverviewService) {
        this.scoreOverviewService = scoreOverviewService;
    }

    @GetMapping("/overview")
    public ResponseEntity<?> getOverview(@RequestParam("quizId") String quizId,
                                         @RequestParam(value = "courseId", required = false) Long courseId,
                                         @RequestParam("studentId") Long studentId) {
        try {
            ScoreOverviewResponse response =
                    scoreOverviewService.getScoreOverview(quizId, courseId, studentId);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取成绩概览失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}




















