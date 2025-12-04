package com.example.smartlearn.controller.ai;

import com.example.smartlearn.dto.request.SubjectiveGradingRequest;
import com.example.smartlearn.dto.request.TeacherReviewRequest;
import com.example.smartlearn.dto.request.SingleQuestionAiRequest;
import com.example.smartlearn.dto.request.BatchQuestionAiRequest;
import com.example.smartlearn.dto.request.BatchRerunRequest;
import com.example.smartlearn.dto.request.AiResultConfirmRequest;
import com.example.smartlearn.dto.request.TeacherManualGradingRequest;
import com.example.smartlearn.dto.request.BatchManualGradingRequest;
import com.example.smartlearn.dto.response.SubjectiveGradingResponse;
import com.example.smartlearn.dto.response.TeacherReviewResponse;
import com.example.smartlearn.dto.response.SubmissionAiResultResponse;
import com.example.smartlearn.dto.response.SingleQuestionAiResponse;
import com.example.smartlearn.dto.response.BatchQuestionAiResponse;
import com.example.smartlearn.dto.response.BatchRerunResponse;
import com.example.smartlearn.dto.response.DocBasedAiResponse;
import com.example.smartlearn.dto.response.TeacherManualGradingResponse;
import com.example.smartlearn.dto.response.BatchManualGradingResponse;
import com.example.smartlearn.service.ai.QuestionAiGradingService;
import com.example.smartlearn.service.ai.IntelligentGradingService;
import com.example.smartlearn.service.ai.TaskQuestionAiService;
import com.example.smartlearn.service.ai.DocBasedAiGradingService;
import com.example.smartlearn.service.teacher.ReportAiScoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/ai-score")
public class AiScoreController {

    @Autowired
    private IntelligentGradingService intelligentGradingService;

    @Autowired
    private QuestionAiGradingService questionAiGradingService;

    @Autowired
    private TaskQuestionAiService taskQuestionAiService;


    @Autowired
    private DocBasedAiGradingService docBasedAiGradingService;

    @Autowired
    private ReportAiScoreService reportAiScoreService;

    /**
     * 智能批改接口：支持两种模式
     * 1. 整份文档解析 + 逐题评分（使用 criteria 参数时）
     * 2. 基于文档的批量批改（使用其他参数时）
     * @param requestBody { "taskId": 123, "criteria": {...} } 或 { "taskId": 123, "studentIds": [...], ... }
     */
    @PostMapping("/task")
    public ResponseEntity<?> aiScoreTask(@RequestBody Map<String, Object> requestBody) {
        try {
            Long taskId = Long.valueOf(requestBody.get("taskId").toString());
            
            // 如果请求中包含 criteria 参数，使用 ReportAiScoreService（远程版本的功能）
            if (requestBody.containsKey("criteria")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> criteria = (Map<String, Object>) requestBody.get("criteria");
                
                System.out.println("[AiScoreController] 开始智能批改，taskId=" + taskId);
                reportAiScoreService.aiScoreTask(taskId, criteria);
                System.out.println("[AiScoreController] 智能批改完成");
                
                // 返回成功响应
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("message", "智能批改完成");
                return ResponseEntity.ok(response);
            } else {
                // 否则使用 DocBasedAiGradingService（本地版本的功能）
                BatchQuestionAiRequest batchRequest = buildBatchRequest(requestBody);
                DocBasedAiResponse response = docBasedAiGradingService.gradeTaskDocuments(taskId, batchRequest);
                return ResponseEntity.ok(response);
            }
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            System.err.println("[AiScoreController] 智能批改异常: " + e.getMessage());
            e.printStackTrace();
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "智能批改失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * 获取任务下所有学生的智能批改结果
     */
    @GetMapping("/task/{taskId}/results")
    public ResponseEntity<?> getTaskAiScoreResults(@PathVariable Long taskId) {
        try {
            com.example.smartlearn.dto.response.TaskAiScoreResultResponse result =
                    reportAiScoreService.getTaskAiScoreResults(taskId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "获取任务智能批改结果失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * 主观题 AI 辅助批改
     */
    @PostMapping("/submission/{submissionId}/subjective")
    public ResponseEntity<?> aiScoreSubmission(@PathVariable Long submissionId,
                                               @RequestBody SubjectiveGradingRequest request) {
        try {
            SubjectiveGradingResponse response =
                    intelligentGradingService.assistSubjectiveReview(submissionId, request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "主观题批改失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    @PostMapping("/question/{answerId}")
    public ResponseEntity<?> gradeQuestion(@PathVariable Long answerId,
                                           @RequestBody(required = false) SingleQuestionAiRequest request) {
        try {
            if (request == null) {
                request = new SingleQuestionAiRequest();
            }
            SingleQuestionAiResponse response = questionAiGradingService.gradeSingleAnswer(answerId, request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "单题 AI 批改失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    @PostMapping("/task/{taskId}/questions")
    public ResponseEntity<?> batchGradeQuestions(@PathVariable Long taskId,
                                                 @RequestBody(required = false) BatchQuestionAiRequest request) {
        try {
            BatchQuestionAiResponse response =
                    taskQuestionAiService.gradeTaskQuestions(taskId, request == null ? new BatchQuestionAiRequest() : request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "批量 AI 批改失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    @PostMapping("/quiz/{quizId}")
    public ResponseEntity<?> gradeQuiz(@PathVariable Long quizId,
                                       @RequestBody(required = false) BatchQuestionAiRequest request) {
        return batchGradeQuestions(quizId, request);
    }

    /**
     * 批量重跑题目批改
     * 重新批改已批改过的题目，保留历史记录，更新分数，并发送通知
     */
    @PostMapping("/task/{taskId}/rerun")
    public ResponseEntity<?> batchRerunQuestions(@PathVariable Long taskId,
                                                  @RequestBody(required = false) BatchRerunRequest request) {
        try {
            BatchRerunResponse response = intelligentGradingService.batchRerunQuestions(
                    taskId, request == null ? new BatchRerunRequest() : request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "批量重跑失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    @PutMapping("/question/{answerId}/confirm")
    public ResponseEntity<?> confirmQuestionResult(@PathVariable Long answerId,
                                                   @RequestBody(required = false) AiResultConfirmRequest request) {
        try {
            boolean accept = request == null || request.getAcceptScore() == null || request.getAcceptScore();
            questionAiGradingService.confirmAiResult(answerId, accept);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "AI结果已确认");
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "确认AI结果失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * 教师复核AI批改结果
     */
    @PutMapping("/result/{resultId}/review")
    public ResponseEntity<?> reviewGradingResult(@PathVariable Long resultId,
                                                 @RequestBody TeacherReviewRequest request) {
        try {
            if (request == null) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "请求体不能为空");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
            }
            
            TeacherReviewResponse response =
                    intelligentGradingService.saveTeacherAdjustment(resultId, request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "教师复核失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * 获取提交的复核历史记录
     */
    @GetMapping("/submission/{submissionId}/review-history")
    public ResponseEntity<?> getReviewHistory(@PathVariable Long submissionId) {
        try {
            List<TeacherReviewResponse.ReviewHistoryItem> history =
                    intelligentGradingService.getReviewHistory(submissionId);
            Map<String, Object> response = new HashMap<>();
            response.put("submissionId", submissionId);
            response.put("reviewHistory", history);
            response.put("reviewCount", history != null ? history.size() : 0);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "获取复核历史失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    @GetMapping("/submission/{submissionId}")
    public ResponseEntity<?> getSubmissionResult(@PathVariable Long submissionId,
                                                 @RequestParam(name = "includeReviews", defaultValue = "false") boolean includeReviews,
                                                 @RequestParam(name = "includeRaw", defaultValue = "false") boolean includeRaw) {
        try {
            SubmissionAiResultResponse response =
                    intelligentGradingService.getGradingResult(submissionId, includeReviews, includeRaw);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "获取提交AI结果失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }


    /**
     * 获取提交的批改详情（用于教师批改前查看）
     * 包含所有题目的信息、学生答案、总分等
     */
    @GetMapping("/submission/{submissionId}/grading-detail")
    public ResponseEntity<?> getSubmissionGradingDetail(@PathVariable Long submissionId) {
        try {
            TeacherManualGradingResponse response =
                    intelligentGradingService.getSubmissionGradingDetail(submissionId);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "获取批改详情失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * 教师自主批改学生作业
     * 支持按题目批改，支持对已批改的作业进行修改
     */
    @PostMapping("/submission/{submissionId}/manual-grade")
    public ResponseEntity<?> manualGradeSubmission(@PathVariable Long submissionId,
                                                   @RequestBody TeacherManualGradingRequest request) {
        try {
            TeacherManualGradingResponse response =
                    intelligentGradingService.manualGradeSubmission(submissionId, request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "教师自主批改失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * 批量教师自主批改学生作业
     * 支持一次批改多个学生的作业
     */
    @PostMapping("/task/{taskId}/batch-manual-grade")
    public ResponseEntity<?> batchManualGradeSubmissions(@PathVariable Long taskId,
                                                         @RequestBody BatchManualGradingRequest request) {
        try {
            BatchManualGradingResponse response =
                    intelligentGradingService.batchManualGradeSubmissions(taskId, request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "批量教师自主批改失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    private BatchQuestionAiRequest buildBatchRequest(Map<String, Object> requestBody) {
        BatchQuestionAiRequest request = new BatchQuestionAiRequest();
        if (requestBody == null) {
            return request;
        }
        request.setStudentIds(convertToLongList(requestBody.get("studentIds")));
        request.setQuestionIds(convertToLongList(requestBody.get("questionIds")));
        if (requestBody.containsKey("maxScore")) {
            Object maxScore = requestBody.get("maxScore");
            if (maxScore != null) {
                request.setMaxScore(Double.parseDouble(maxScore.toString()));
            }
        }
        // 解析全局得分点配置
        if (requestBody.get("scoringPoints") instanceof List<?> points) {
            request.setScoringPoints(points.stream()
                    .filter(Map.class::isInstance)
                    .map(item -> (Map<String, Object>) item)
                    .collect(Collectors.toList()));
        }
        // 解析按题目ID配置的得分点
        if (requestBody.get("questionScoringPoints") instanceof Map<?, ?> questionPointsMap) {
            @SuppressWarnings("unchecked")
            Map<String, Object> typedMap = (Map<String, Object>) questionPointsMap;
            Map<Long, List<Map<String, Object>>> questionScoringPoints = new HashMap<>();
            for (Map.Entry<String, Object> entry : typedMap.entrySet()) {
                try {
                    Long questionId = Long.parseLong(entry.getKey());
                    if (entry.getValue() instanceof List<?> pointsList) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> points = (List<Map<String, Object>>) pointsList.stream()
                                .filter(Map.class::isInstance)
                                .map(item -> (Map<String, Object>) item)
                                .collect(Collectors.toList());
                        if (!points.isEmpty()) {
                            questionScoringPoints.put(questionId, points);
                        }
                    }
                } catch (NumberFormatException e) {
                    // 忽略无效的题目ID
                }
            }
            if (!questionScoringPoints.isEmpty()) {
                request.setQuestionScoringPoints(questionScoringPoints);
            }
        }
        return request;
    }

    private List<Long> convertToLongList(Object value) {
        if (!(value instanceof List<?> list)) {
            return null;
        }
        List<Long> result = list.stream()
                .map(item -> {
                    if (item == null) return null;
                    try {
                        return Long.parseLong(item.toString());
                    } catch (NumberFormatException ex) {
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
        return result.isEmpty() ? null : result;
    }
}
