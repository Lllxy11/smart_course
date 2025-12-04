package com.example.smartlearn.controller.ai;

import com.example.smartlearn.dto.request.GenerateFeedbackRequest;
import com.example.smartlearn.dto.response.GenerateFeedbackResponse;
import com.example.smartlearn.dto.response.FeedbackListResponse;
import com.example.smartlearn.dto.response.BatchRecommendationResponse;
import com.example.smartlearn.dto.request.BatchRecommendRequest;
import com.example.smartlearn.service.ai.PersonalizedFeedbackService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/ai-feedback")
public class AiFeedbackController {

    private final PersonalizedFeedbackService personalizedFeedbackService;

    public AiFeedbackController(PersonalizedFeedbackService personalizedFeedbackService) {
        this.personalizedFeedbackService = personalizedFeedbackService;
    }

    @PostMapping("/submission/{submissionId}")
    public ResponseEntity<?> generateFeedback(@PathVariable Long submissionId,
                                              @RequestBody(required = false) GenerateFeedbackRequest request) {
        try {
            if (request == null) {
                request = new GenerateFeedbackRequest();
            }
            GenerateFeedbackResponse response =
                    personalizedFeedbackService.generateFeedback(submissionId, request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "生成个性化反馈失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @GetMapping("/task/{taskId}")
    public ResponseEntity<?> listFeedbackByTask(@PathVariable Long taskId,
                                                @RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "20") int size,
                                                @RequestParam(required = false) Long studentId,
                                                @RequestParam(required = false) String status) {
        try {
            FeedbackListResponse response =
                    personalizedFeedbackService.listFeedbackByTask(taskId, page, size, studentId, status);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "查询反馈失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @PostMapping("/task/{taskId}/recommendations")
    public ResponseEntity<?> batchRecommend(@PathVariable Long taskId,
                                            @RequestBody(required = false) BatchRecommendRequest request) {
        try {
            BatchRecommendationResponse response =
                    personalizedFeedbackService.recommendResources(taskId, request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "批量推荐失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}

