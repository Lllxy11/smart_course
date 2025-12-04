package com.example.smartlearn.service.ai;

import com.example.smartlearn.dto.request.SubjectiveGradingRequest;
import com.example.smartlearn.dto.request.TeacherReviewRequest;
import com.example.smartlearn.dto.request.SingleQuestionAiRequest;
import com.example.smartlearn.dto.request.BatchRerunRequest;
import com.example.smartlearn.dto.request.TeacherManualGradingRequest;
import com.example.smartlearn.dto.request.BatchManualGradingRequest;
import com.example.smartlearn.dto.response.SubjectiveGradingResponse;
import com.example.smartlearn.dto.response.TeacherReviewResponse;
import com.example.smartlearn.dto.response.SubmissionAiResultResponse;
import com.example.smartlearn.dto.response.SingleQuestionAiResponse;
import com.example.smartlearn.dto.response.BatchRerunResponse;
import com.example.smartlearn.dto.response.TeacherManualGradingResponse;
import com.example.smartlearn.dto.response.BatchManualGradingResponse;
import com.example.smartlearn.model.AiGradingResult;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.StudentAnswer;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.model.Notification;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.repository.AiGradingResultRepository;
import com.example.smartlearn.repository.StudentAnswerRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.repository.NotificationRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.TeacherRepository;
import com.example.smartlearn.model.Teacher;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class IntelligentGradingService {

    private static final Logger logger = LoggerFactory.getLogger(IntelligentGradingService.class);

    private final SubmissionRepository submissionRepository;
    private final StudentAnswerRepository studentAnswerRepository;
    private final AiGradingResultRepository aiGradingResultRepository;
    private final QuestionAiGradingService questionAiGradingService;
    private final ObjectMapper objectMapper;
    private final NotificationRepository notificationRepository;
    private final TaskRepository taskRepository;
    private final TeacherRepository teacherRepository;

    public IntelligentGradingService(SubmissionRepository submissionRepository,
                                     StudentAnswerRepository studentAnswerRepository,
                                     AiGradingResultRepository aiGradingResultRepository,
                                     QuestionAiGradingService questionAiGradingService,
                                     ObjectMapper objectMapper,
                                     NotificationRepository notificationRepository,
                                     TaskRepository taskRepository,
                                     TeacherRepository teacherRepository) {
        this.submissionRepository = submissionRepository;
        this.studentAnswerRepository = studentAnswerRepository;
        this.aiGradingResultRepository = aiGradingResultRepository;
        this.questionAiGradingService = questionAiGradingService;
        this.objectMapper = objectMapper;
        this.notificationRepository = notificationRepository;
        this.taskRepository = taskRepository;
        this.teacherRepository = teacherRepository;
    }

    @Transactional
    public SubjectiveGradingResponse assistSubjectiveReview(Long submissionId,
                                                            SubjectiveGradingRequest request) throws Exception {
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("提交记录不存在"));
        if (request.getCriteria() == null || request.getCriteria().isEmpty()) {
            throw new IllegalArgumentException("评分维度不能为空");
        }

        List<StudentAnswer> answers = resolveTargetAnswers(submissionId, request.getAnswerIds());
        if (answers.isEmpty()) {
            throw new IllegalArgumentException("未找到可供评分的主观题答案");
        }

        List<Map<String, Object>> scoringPoints = buildScoringPoints(request.getCriteria());
        double maxScore = request.getCriteria().values().stream()
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .sum();
        if (maxScore <= 0) {
            maxScore = 10D;
        }

        Map<String, Double> subjectiveScores = new LinkedHashMap<>();
        StringBuilder summaryBuilder = new StringBuilder("AI评分完成：");

        for (StudentAnswer answer : answers) {
            SingleQuestionAiRequest singleRequest = new SingleQuestionAiRequest();
            singleRequest.setMaxScore(maxScore);
            singleRequest.setScoringPoints(scoringPoints);

            SingleQuestionAiResponse singleResponse =
                    questionAiGradingService.gradeSingleAnswer(answer.getId(), singleRequest);
            String key = "Q" + answer.getQuestion().getId();
            subjectiveScores.put(key, singleResponse.getScore());
            summaryBuilder.append(key)
                    .append("得分")
                    .append(singleResponse.getScore())
                    .append("；");
        }

        boolean requiresReview = Boolean.TRUE.equals(request.getRequireReview());
        boolean applyResult = Boolean.TRUE.equals(request.getApplyResult());

        AiGradingResult gradingResult = new AiGradingResult();
        gradingResult.setSubmission(submission);
        gradingResult.setSummary(summaryBuilder.toString());
        gradingResult.setRequiresReview(requiresReview);
        gradingResult.setResultJson(objectMapper.writeValueAsString(subjectiveScores));
        gradingResult = aiGradingResultRepository.save(gradingResult);

        if (applyResult) {
            double totalScore = subjectiveScores.values().stream().mapToDouble(Double::doubleValue).sum();
            submission.setGrade(BigDecimal.valueOf(totalScore));
            submission.setFeedback("AI自动批改：" + gradingResult.getSummary());
            submissionRepository.save(submission);
        }

        SubjectiveGradingResponse response = new SubjectiveGradingResponse();
        response.setSubmissionId(submissionId);
        response.setAiGradingResultId(gradingResult.getId());
        response.setSubjectiveScores(subjectiveScores);
        response.setAiSummary(gradingResult.getSummary());
        response.setRequiresTeacherReview(requiresReview);
        response.setAppliedToSubmission(applyResult);
        return response;
    }

    @Transactional
    public SubmissionAiResultResponse getGradingResult(Long submissionId,
                                                       boolean includeReviews,
                                                       boolean includeRaw) throws Exception {
        logger.info("[getGradingResult] 开始查询提交的AI评分结果, submissionId={}", submissionId);
        
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("提交记录不存在"));

        SubmissionAiResultResponse response = new SubmissionAiResultResponse();
        response.setSubmissionId(submissionId);
        try {
            response.setTotalScore(submission.getGrade() == null ? null : submission.getGrade().doubleValue());
        } catch (Exception e) {
            logger.warn("[getGradingResult] 设置总分失败: {}", e.getMessage());
        }

        Map<String, Double> objectiveScores = buildObjectiveScores(submissionId);
        if (!objectiveScores.isEmpty()) {
            response.setObjectiveScores(objectiveScores);
        }

        List<AiGradingResult> results = aiGradingResultRepository
                .findBySubmissionIdOrderByCreatedAtAsc(submissionId);
        logger.info("[getGradingResult] 查询到 ai_grading_results 记录数: {}, submissionId={}", results.size(), submissionId);
        
        if (!results.isEmpty()) {
            AiGradingResult latest = results.get(results.size() - 1);
            // 暴露最近一次 AI 评分结果的 ID，供前端"教师复核"使用
            // 这是最重要的字段，必须设置，即使后续解析失败也要保证能返回 resultId
            response.setResultId(latest.getId());
            logger.info("[getGradingResult] 找到AI评分结果, resultId={}, submissionId={}", latest.getId(), submissionId);
            
            // 安全地提取分数，即使 resultJson 结构复杂也不会失败
            Map<String, Double> subjectiveScores = null;
            try {
                subjectiveScores = extractScores(latest);
            } catch (Exception e) {
                logger.warn("[getGradingResult] 提取分数失败，尝试从复杂结构中提取: {}", e.getMessage());
                // 尝试从复杂结构中提取分数
                try {
                    if (latest.getResultJson() != null && !latest.getResultJson().trim().isEmpty()) {
                        Map<String, Object> resultData = objectMapper.readValue(
                                latest.getResultJson(), 
                                new TypeReference<Map<String, Object>>() {});
                        subjectiveScores = new LinkedHashMap<>();
                        
                        // 尝试提取 TOTAL
                        Object totalObj = resultData.get("TOTAL");
                        if (totalObj != null) {
                            if (totalObj instanceof Number) {
                                subjectiveScores.put("TOTAL", ((Number) totalObj).doubleValue());
                            }
                        }
                        
                        // 尝试提取 c1-c6
                        for (int i = 1; i <= 6; i++) {
                            String key = "c" + i;
                            Object value = resultData.get(key);
                            if (value != null && value instanceof Number) {
                                subjectiveScores.put(key, ((Number) value).doubleValue());
                            }
                        }
                    }
                } catch (Exception e2) {
                    logger.warn("[getGradingResult] 从复杂结构提取分数也失败: {}", e2.getMessage());
                }
            }
            
            if (subjectiveScores != null && !subjectiveScores.isEmpty()) {
                response.setSubjectiveScores(subjectiveScores);
            }
            try {
                response.setAiSummary(latest.getSummary());
            } catch (Exception e) {
                logger.warn("[getGradingResult] 设置摘要失败: {}", e.getMessage());
            }
            
            try {
                response.setRequiresTeacherReview(latest.getRequiresReview());
            } catch (Exception e) {
                logger.warn("[getGradingResult] 设置复核要求失败: {}", e.getMessage());
            }
            
            if (includeRaw) {
                try {
                    response.setRawAiScores(latest.getResultJson());
                } catch (Exception e) {
                    logger.warn("[getGradingResult] 设置原始分数失败: {}", e.getMessage());
                }
            }
            
            // 解析题目级别的详细信息
            try {
                if (latest.getResultJson() != null && !latest.getResultJson().trim().isEmpty()) {
                    Map<String, Object> resultData = objectMapper.readValue(
                            latest.getResultJson(), 
                            new TypeReference<Map<String, Object>>() {});
                    Object questionsObj = resultData.get("questions");
                    if (questionsObj instanceof List && !((List<?>) questionsObj).isEmpty()) {
                        List<SubmissionAiResultResponse.QuestionDetail> questionDetails = new ArrayList<>();
                        for (Object qObj : (List<?>) questionsObj) {
                            if (qObj instanceof Map) {
                                try {
                                    @SuppressWarnings("unchecked")
                                    Map<String, Object> question = (Map<String, Object>) qObj;
                                    SubmissionAiResultResponse.QuestionDetail detail = 
                                            new SubmissionAiResultResponse.QuestionDetail();
                                    
                                    // 安全地解析 questionId
                                    Object questionIdObj = question.get("questionId");
                                    if (questionIdObj != null) {
                                        try {
                                            if (questionIdObj instanceof Number) {
                                                detail.setQuestionId(((Number) questionIdObj).longValue());
                                            } else if (questionIdObj instanceof String) {
                                                detail.setQuestionId(Long.parseLong((String) questionIdObj));
                                            }
                                        } catch (Exception e) {
                                            logger.warn("[getGradingResult] 解析 questionId 失败: {}", e.getMessage());
                                        }
                                    }
                                    
                                    // 安全地解析 score
                                    Object scoreObj = question.get("score");
                                    if (scoreObj != null) {
                                        try {
                                            if (scoreObj instanceof Number) {
                                                detail.setScore(((Number) scoreObj).doubleValue());
                                            } else if (scoreObj instanceof String) {
                                                detail.setScore(Double.parseDouble((String) scoreObj));
                                            }
                                        } catch (Exception e) {
                                            logger.warn("[getGradingResult] 解析 score 失败: {}", e.getMessage());
                                        }
                                    }
                                    
                                    // 安全地解析 isCorrect
                                    Object isCorrectObj = question.get("isCorrect");
                                    if (isCorrectObj != null) {
                                        try {
                                            if (isCorrectObj instanceof Boolean) {
                                                detail.setIsCorrect((Boolean) isCorrectObj);
                                            } else if (isCorrectObj instanceof String) {
                                                detail.setIsCorrect(Boolean.parseBoolean((String) isCorrectObj));
                                            }
                                        } catch (Exception e) {
                                            logger.warn("[getGradingResult] 解析 isCorrect 失败: {}", e.getMessage());
                                        }
                                    }
                                    
                                    // 安全地设置字符串字段
                                    Object feedbackObj = question.get("feedback");
                                    if (feedbackObj != null) {
                                        detail.setFeedback(feedbackObj.toString());
                                    }
                                    
                                    Object questionTypeObj = question.get("questionType");
                                    if (questionTypeObj != null) {
                                        detail.setQuestionType(questionTypeObj.toString());
                                    }
                                    
                                    // 安全地解析 maxScore
                                    Object maxScoreObj = question.get("maxScore");
                                    if (maxScoreObj != null) {
                                        try {
                                            if (maxScoreObj instanceof Number) {
                                                detail.setMaxScore(((Number) maxScoreObj).doubleValue());
                                            } else if (maxScoreObj instanceof String) {
                                                detail.setMaxScore(Double.parseDouble((String) maxScoreObj));
                                            }
                                        } catch (Exception e) {
                                            logger.warn("[getGradingResult] 解析 maxScore 失败: {}", e.getMessage());
                                        }
                                    }
                                    
                                    Object studentAnswerObj = question.get("studentAnswer");
                                    if (studentAnswerObj != null) {
                                        detail.setStudentAnswer(studentAnswerObj.toString());
                                    }
                                    
                                    // 解析 pointScores
                                    Object pointScoresObj = question.get("pointScores");
                                    if (pointScoresObj instanceof List && !((List<?>) pointScoresObj).isEmpty()) {
                                        List<SubmissionAiResultResponse.PointScore> pointScores = new ArrayList<>();
                                        for (Object psObj : (List<?>) pointScoresObj) {
                                            if (psObj instanceof Map) {
                                                try {
                                                    @SuppressWarnings("unchecked")
                                                    Map<String, Object> ps = (Map<String, Object>) psObj;
                                                    SubmissionAiResultResponse.PointScore pointScore = 
                                                            new SubmissionAiResultResponse.PointScore();
                                                    
                                                    Object pointObj = ps.get("point");
                                                    if (pointObj != null) {
                                                        pointScore.setPoint(pointObj.toString());
                                                    }
                                                    
                                                    Object psScoreObj = ps.get("score");
                                                    if (psScoreObj != null) {
                                                        try {
                                                            if (psScoreObj instanceof Number) {
                                                                pointScore.setScore(((Number) psScoreObj).doubleValue());
                                                            } else if (psScoreObj instanceof String) {
                                                                pointScore.setScore(Double.parseDouble((String) psScoreObj));
                                                            }
                                                        } catch (Exception e) {
                                                            logger.warn("[getGradingResult] 解析 pointScore.score 失败: {}", e.getMessage());
                                                        }
                                                    }
                                                    
                                                    Object psMaxScoreObj = ps.get("maxScore");
                                                    if (psMaxScoreObj != null) {
                                                        try {
                                                            if (psMaxScoreObj instanceof Number) {
                                                                pointScore.setMaxScore(((Number) psMaxScoreObj).doubleValue());
                                                            } else if (psMaxScoreObj instanceof String) {
                                                                pointScore.setMaxScore(Double.parseDouble((String) psMaxScoreObj));
                                                            }
                                                        } catch (Exception e) {
                                                            logger.warn("[getGradingResult] 解析 pointScore.maxScore 失败: {}", e.getMessage());
                                                        }
                                                    }
                                                    
                                                    Object commentObj = ps.get("comment");
                                                    if (commentObj != null) {
                                                        pointScore.setComment(commentObj.toString());
                                                    }
                                                    
                                                    pointScores.add(pointScore);
                                                } catch (Exception e) {
                                                    logger.warn("[getGradingResult] 解析 pointScore 失败: {}", e.getMessage());
                                                }
                                            }
                                        }
                                        detail.setPointScores(pointScores);
                                    }
                                    
                                    questionDetails.add(detail);
                                } catch (Exception e) {
                                    logger.warn("[getGradingResult] 解析单个题目详细信息失败: {}", e.getMessage());
                                }
                            }
                        }
                        if (!questionDetails.isEmpty()) {
                            response.setQuestionDetails(questionDetails);
                            logger.info("[getGradingResult] 解析了 {} 道题的详细信息", questionDetails.size());
                        }
                    }
                }
            } catch (Exception e) {
                logger.warn("[getGradingResult] 解析题目详细信息失败: {}, resultJson length: {}", 
                        e.getMessage(), latest.getResultJson() != null ? latest.getResultJson().length() : 0);
                // 不抛出异常，允许继续处理其他数据
            }
        } else {
            // 如果没有 ai_grading_results 记录，但 submission 有 report_ai_score，则自动创建一个记录
            String reportAiScore = submission.getReportAiScore();
            if (reportAiScore != null && !reportAiScore.trim().isEmpty()) {
                logger.info("[getGradingResult] 未找到 ai_grading_results 记录，但 submission 有 report_ai_score，自动创建记录, submissionId={}", submissionId);
                try {
                    // 尝试从 report_ai_score 中提取分数信息
                    Map<String, Object> reportData = objectMapper.readValue(reportAiScore, new TypeReference<Map<String, Object>>() {});
                    Map<String, Double> scoreMap = new LinkedHashMap<>();
                    if (reportData != null) {
                        for (Map.Entry<String, Object> entry : reportData.entrySet()) {
                            Object value = entry.getValue();
                            if (value instanceof Number) {
                                scoreMap.put(entry.getKey(), ((Number) value).doubleValue());
                            }
                        }
                    }
                    
                    // 计算平均分或总分
                    double avgScore = scoreMap.values().stream()
                            .mapToDouble(Double::doubleValue)
                            .average()
                            .orElse(submission.getGrade() != null ? submission.getGrade().doubleValue() : 0.0);
                    
                    AiGradingResult newResult = new AiGradingResult();
                    newResult.setSubmission(submission);
                    newResult.setSummary("报告智能批改：总分 " + avgScore);
                    newResult.setRequiresReview(Boolean.TRUE);
                    newResult.setResultJson(objectMapper.writeValueAsString(scoreMap));
                    newResult = aiGradingResultRepository.save(newResult);
                    
                    response.setResultId(newResult.getId());
                    response.setSubjectiveScores(scoreMap);
                    response.setAiSummary(newResult.getSummary());
                    response.setRequiresTeacherReview(Boolean.TRUE);
                    if (includeRaw) {
                        response.setRawAiScores(newResult.getResultJson());
                    }
                    logger.info("[getGradingResult] 自动创建 ai_grading_results 记录成功, resultId={}, submissionId={}", newResult.getId(), submissionId);
                } catch (Exception e) {
                    logger.warn("[getGradingResult] 从 report_ai_score 创建记录失败, submissionId={}, error={}", submissionId, e.getMessage());
                }
            } else {
                logger.warn("[getGradingResult] 未找到 ai_grading_results 记录，且 submission 也没有 report_ai_score, submissionId={}", submissionId);
            }
        }

        if (includeReviews) {
            // 重新查询一次，确保包含可能刚创建的记录
            List<AiGradingResult> allResults = aiGradingResultRepository
                    .findBySubmissionIdOrderByCreatedAtAsc(submissionId);
            List<SubmissionAiResultResponse.SubjectiveReviewItem> reviewItems = new ArrayList<>();
            for (AiGradingResult result : allResults) {
                if (result.getReviewerId() != null) {
                    SubmissionAiResultResponse.SubjectiveReviewItem item =
                            new SubmissionAiResultResponse.SubjectiveReviewItem();
                    item.setReviewerId(result.getReviewerId());
                    item.setComment(result.getTeacherComment());
                    Map<String, Double> adjustedScores = parseScores(result.getAdjustedScoresJson());
                    if (adjustedScores != null && !adjustedScores.isEmpty()) {
                        double sum = adjustedScores.values().stream().mapToDouble(Double::doubleValue).sum();
                        item.setAdjustedScore(sum);
                    }
                    item.setReviewedAt(result.getReviewedAt());
                    reviewItems.add(item);
                }
            }
            response.setSubjectiveReviews(reviewItems);
        }

        return response;
    }

    /**
     * 教师复核AI批改结果
     * 支持多次复核，每次复核都创建新记录
     */
    @Transactional
    public TeacherReviewResponse saveTeacherAdjustment(Long resultId,
                                                       TeacherReviewRequest request) throws Exception {
        logger.info("[saveTeacherAdjustment] ========== 开始教师复核 ==========");
        logger.info("[saveTeacherAdjustment] resultId={}, reviewerId={}, comment={}, adjustedScores={}, questionAdjustments={}, applyToSubmission={}", 
                resultId, 
                request != null ? request.getReviewerId() : "null", 
                request != null ? request.getComment() : "null",
                request != null ? request.getAdjustedScores() : "null",
                request != null && request.getQuestionAdjustments() != null ? request.getQuestionAdjustments().size() : "null",
                request != null ? request.getApplyToSubmission() : "null");
        
        if (request == null) {
            throw new IllegalArgumentException("请求体不能为空");
        }

        Long submissionIdFromRequest = request.getSubmissionId();

        // 兼容多种调用方式：resultId 可能是 ai_grading_results.id 或 submissionId
        Optional<AiGradingResult> optional = aiGradingResultRepository.findById(resultId);

        AiGradingResult gradingResult = null;
        Submission submission = null;
        if (optional.isPresent()) {
            gradingResult = optional.get();
            submission = gradingResult.getSubmission();
            logger.info("[saveTeacherAdjustment] ✓ 通过 resultId 找到记录, resultId={}, submissionId={}",
                    resultId, submission != null ? submission.getId() : "null");
        } else {
            // 把 resultId 或 request.submissionId 当成 submissionId 处理
            Long submissionId = submissionIdFromRequest != null ? submissionIdFromRequest : resultId;
            logger.info("[saveTeacherAdjustment] 尝试作为 submissionId 处理, submissionId={}", submissionId);
            if (submissionId == null) {
                throw new IllegalArgumentException("resultId或submissionId必须提供有效值");
            }

            List<AiGradingResult> bySubmission = aiGradingResultRepository
                    .findBySubmissionIdOrderByCreatedAtAsc(submissionId);
            if (!bySubmission.isEmpty()) {
                gradingResult = bySubmission.get(bySubmission.size() - 1);
                submission = gradingResult.getSubmission();
                logger.info("[saveTeacherAdjustment] ✓ 通过 submissionId 找到记录, submissionId={}, resultId={}", submissionId, gradingResult.getId());
            } else {
                // 尝试查找 submission
                submission = submissionRepository.findById(submissionId).orElse(null);
                if (submission == null) {
                    throw new IllegalArgumentException("无法找到对应的AI评分记录或提交记录，传入ID: " + submissionId);
                }

                // 创建新的评分结果记录用于复核
                gradingResult = new AiGradingResult();
                gradingResult.setSubmission(submission);
                gradingResult.setSummary("教师人工复核结果");
                gradingResult.setRequiresReview(Boolean.FALSE);
            }
        }

        if (submission == null) {
            throw new IllegalArgumentException("无法找到对应的提交记录");
        }
        
        // 查询该提交的所有复核记录，确定这是第几次复核
        List<AiGradingResult> allReviews = aiGradingResultRepository
                .findBySubmissionIdOrderByCreatedAtAsc(submission.getId());
        int reviewRound = (int) allReviews.stream()
                .filter(r -> r.getReviewerId() != null || 
                        (r.getTeacherComment() != null && !r.getTeacherComment().trim().isEmpty()))
                .count() + 1;
        
        // 创建新的复核记录（而不是更新现有记录）
        AiGradingResult newReviewResult = new AiGradingResult();
        newReviewResult.setSubmission(submission);
        
        // 保留原有的AI评分结果（如果有）
        if (gradingResult.getResultJson() != null && !gradingResult.getResultJson().trim().isEmpty()) {
            newReviewResult.setResultJson(gradingResult.getResultJson());
        }
        if (gradingResult.getSummary() != null) {
            newReviewResult.setSummary(gradingResult.getSummary());
                }
        
        // 设置复核信息
        newReviewResult.setReviewerId(request.getReviewerId());
        newReviewResult.setTeacherComment(request.getComment());
        newReviewResult.setRequiresReview(Boolean.FALSE);
        newReviewResult.setReviewedAt(LocalDateTime.now());
        
        // 保存调整分数信息
        Map<String, Object> adjustmentData = new LinkedHashMap<>();
        if (request.getAdjustedScores() != null && !request.getAdjustedScores().isEmpty()) {
            adjustmentData.put("totalAdjustedScores", request.getAdjustedScores());
        }
        if (request.getQuestionAdjustments() != null && !request.getQuestionAdjustments().isEmpty()) {
            adjustmentData.put("questionAdjustments", request.getQuestionAdjustments());
        }
        if (!adjustmentData.isEmpty()) {
            try {
                newReviewResult.setAdjustedScoresJson(objectMapper.writeValueAsString(adjustmentData));
            } catch (Exception e) {
                logger.warn("[saveTeacherAdjustment] 序列化 adjustmentData 失败: {}", e.getMessage());
            }
        }
        
        try {
            newReviewResult = aiGradingResultRepository.save(newReviewResult);
            logger.info("[saveTeacherAdjustment] 保存复核结果成功（第{}次复核）, resultId={}, submissionId={}, reviewerId={}", 
                    reviewRound,
                    newReviewResult.getId(), 
                    submission.getId(),
                    newReviewResult.getReviewerId());
        } catch (Exception e) {
            logger.error("[saveTeacherAdjustment] 保存复核结果失败: {}", e.getMessage(), e);
            throw new IllegalArgumentException("保存复核结果失败: " + e.getMessage());
        }

        // 如果存在分数调整，默认就应用到 student_answer 和 submission
        // 兼容旧前端：未显式传 applyToSubmission 时，视为需要应用
        boolean applyToSubmission = request.getApplyToSubmission() == null
                ? (request.getAdjustedScores() != null && !request.getAdjustedScores().isEmpty())
                || (request.getQuestionAdjustments() != null && !request.getQuestionAdjustments().isEmpty())
                : Boolean.TRUE.equals(request.getApplyToSubmission());

        if (applyToSubmission && submission != null) {
            logger.info("[saveTeacherAdjustment] 开始应用调整后的分数到 submission 和 student_answer");
            
            double totalAdjustedScore = 0.0;
            int adjustedQuestionCount = 0;
            
            // 处理按题目调整的分数
            if (request.getQuestionAdjustments() != null && !request.getQuestionAdjustments().isEmpty()) {
                List<StudentAnswer> answers = studentAnswerRepository.findBySubmissionId(submission.getId());
                if (answers != null && !answers.isEmpty()) {
                for (Map<String, Object> adjustment : request.getQuestionAdjustments()) {
                        if (adjustment == null) {
                            continue;
                        }
                        
                    Object questionIdObj = adjustment.get("questionId");
                    Object adjustedScoreObj = adjustment.get("adjustedScore");
                    Object commentObj = adjustment.get("comment");
                    
                    if (questionIdObj != null && adjustedScoreObj != null) {
                            try {
                        Long questionId = questionIdObj instanceof Number 
                                ? ((Number) questionIdObj).longValue() 
                                : Long.parseLong(questionIdObj.toString());
                        Double adjustedScore = adjustedScoreObj instanceof Number 
                                ? ((Number) adjustedScoreObj).doubleValue() 
                                : Double.parseDouble(adjustedScoreObj.toString());
                        
                        // 查找对应的 student_answer
                        for (StudentAnswer answer : answers) {
                                    if (answer != null && answer.getQuestion() != null && 
                                            answer.getQuestion().getId().equals(questionId)) {
                                        // 如果是首次复核，保存原始分数
                                        if (answer.getOriginalScore() == null && answer.getScore() != null) {
                                            answer.setOriginalScore(answer.getScore());
                                        }
                                        
                                // 更新 student_answer 的分数
                                answer.setScore(BigDecimal.valueOf(adjustedScore));
                                answer.setIsReviewed(Boolean.TRUE);
                                answer.setReviewedAt(LocalDateTime.now());
                                answer.setReviewerId(request.getReviewerId());
                                if (commentObj != null) {
                                    answer.setReviewComment(commentObj.toString());
                                }
                                        
                                studentAnswerRepository.save(answer);
                                
                                totalAdjustedScore += adjustedScore;
                                adjustedQuestionCount++;
                                logger.info("[saveTeacherAdjustment] 更新 student_answer, questionId={}, adjustedScore={}", 
                                        questionId, adjustedScore);
                                break;
                                    }
                                }
                            } catch (Exception e) {
                                logger.warn("[saveTeacherAdjustment] 处理题目调整失败: {}", e.getMessage());
                            }
                        }
                    }
                }
            }
            
            // 如果设置了总体调整分数，更新 submission 的总分
            if (request.getAdjustedScores() != null && request.getAdjustedScores().containsKey("TOTAL")) {
                Double totalScore = request.getAdjustedScores().get("TOTAL");
                submission.setGrade(BigDecimal.valueOf(totalScore));
                logger.info("[saveTeacherAdjustment] 更新 submission 总分, submissionId={}, totalScore={}", 
                        submission.getId(), totalScore);
            } else if (adjustedQuestionCount > 0) {
                // 如果没有设置总体分数，但有按题目调整，则使用题目分数的总和
                submission.setGrade(BigDecimal.valueOf(totalAdjustedScore));
                logger.info("[saveTeacherAdjustment] 根据题目调整分数更新 submission 总分, submissionId={}, totalScore={}", 
                        submission.getId(), totalAdjustedScore);
            }
            
            // 更新 submission 的反馈
            if (request.getComment() != null && !request.getComment().trim().isEmpty()) {
                String existingFeedback = submission.getFeedback();
                String newFeedback = "教师复核：" + request.getComment();
                if (existingFeedback != null && !existingFeedback.trim().isEmpty()) {
                    submission.setFeedback(existingFeedback + "\n" + newFeedback);
                } else {
                    submission.setFeedback(newFeedback);
                }
            }
            
            submissionRepository.save(submission);
            logger.info("[saveTeacherAdjustment] 应用调整后的分数完成, submissionId={}, adjustedQuestionCount={}", 
                    submission.getId(), adjustedQuestionCount);
        }

        TeacherReviewResponse response = new TeacherReviewResponse();
        response.setResultId(newReviewResult.getId());
        response.setReviewerId(newReviewResult.getReviewerId());
        response.setReviewerComment(newReviewResult.getTeacherComment());
        
        // 解析调整后的分数
        Map<String, Object> adjustmentDataParsed = null;
        try {
            if (newReviewResult.getAdjustedScoresJson() != null) {
                adjustmentDataParsed = objectMapper.readValue(
                        newReviewResult.getAdjustedScoresJson(), 
                        new TypeReference<Map<String, Object>>() {});
            }
        } catch (Exception e) {
            logger.warn("[saveTeacherAdjustment] 解析 adjustedScoresJson 失败: {}", e.getMessage());
        }
        
        if (adjustmentDataParsed != null && adjustmentDataParsed.containsKey("totalAdjustedScores")) {
            @SuppressWarnings("unchecked")
            Map<String, Double> totalScores = (Map<String, Double>) adjustmentDataParsed.get("totalAdjustedScores");
            response.setAdjustedScores(totalScores);
        } else {
            response.setAdjustedScores(parseScores(newReviewResult.getAdjustedScoresJson()));
        }
        
        response.setRequiresTeacherReview(newReviewResult.getRequiresReview());
        response.setReviewedAt(newReviewResult.getReviewedAt());
        
        // 加载复核历史记录
        List<TeacherReviewResponse.ReviewHistoryItem> reviewHistory = 
                loadReviewHistory(submission.getId());
        response.setReviewHistory(reviewHistory);
        response.setReviewCount(reviewHistory != null ? reviewHistory.size() : 0);
        response.setSuccess(Boolean.TRUE);
        response.setMessage("复核成功");
        
        logger.info("[saveTeacherAdjustment] ========== 教师复核完成 ==========");
        return response;
    }

    /**
     * 加载复核历史记录
     */
    private List<TeacherReviewResponse.ReviewHistoryItem> loadReviewHistory(Long submissionId) {
        try {
            List<AiGradingResult> allResults = aiGradingResultRepository
                    .findBySubmissionIdOrderByCreatedAtAsc(submissionId);
            
            List<TeacherReviewResponse.ReviewHistoryItem> history = new ArrayList<>();
            int reviewRound = 0;
            
            for (AiGradingResult result : allResults) {
                // 只包含有复核信息的记录（有复核人ID或复核意见）
                if (result.getReviewerId() != null || 
                        (result.getTeacherComment() != null && !result.getTeacherComment().trim().isEmpty())) {
                    reviewRound++;
                    
                    TeacherReviewResponse.ReviewHistoryItem item = 
                            new TeacherReviewResponse.ReviewHistoryItem();
                    item.setReviewId(result.getId());
                    item.setReviewerId(result.getReviewerId());
                    item.setComment(result.getTeacherComment());
                    item.setReviewedAt(result.getReviewedAt());
                    item.setReviewRound(reviewRound);
                    
                    // 尝试获取复核人姓名
                    if (result.getReviewerId() != null) {
                        try {
                            Teacher teacher = teacherRepository.findById(result.getReviewerId()).orElse(null);
                            if (teacher != null) {
                                item.setReviewerName(teacher.getName());
                            }
                        } catch (Exception e) {
                            logger.debug("[loadReviewHistory] 获取复核人姓名失败: {}", e.getMessage());
                        }
                    }
                    
                    // 解析调整分数
                    try {
                        if (result.getAdjustedScoresJson() != null && 
                                !result.getAdjustedScoresJson().trim().isEmpty()) {
                            Map<String, Object> adjustmentData = objectMapper.readValue(
                                    result.getAdjustedScoresJson(),
                                    new TypeReference<Map<String, Object>>() {});
                            
                            // 提取总体调整分数
                            if (adjustmentData.containsKey("totalAdjustedScores")) {
                                @SuppressWarnings("unchecked")
                                Map<String, Double> totalScores = 
                                        (Map<String, Double>) adjustmentData.get("totalAdjustedScores");
                                item.setAdjustedScores(totalScores);
                            }
                            
                            // 提取题目级别的调整
                            if (adjustmentData.containsKey("questionAdjustments")) {
                                @SuppressWarnings("unchecked")
                                List<Map<String, Object>> questionAdjustments = 
                                        (List<Map<String, Object>>) adjustmentData.get("questionAdjustments");
                                
                                List<TeacherReviewResponse.QuestionAdjustment> adjustments = new ArrayList<>();
                                for (Map<String, Object> adj : questionAdjustments) {
                                    if (adj == null) continue;
                                    
                                    TeacherReviewResponse.QuestionAdjustment qa = 
                                            new TeacherReviewResponse.QuestionAdjustment();
                                    
                                    Object questionIdObj = adj.get("questionId");
                                    if (questionIdObj != null) {
                                        Long questionId = questionIdObj instanceof Number
                                                ? ((Number) questionIdObj).longValue()
                                                : Long.parseLong(questionIdObj.toString());
                                        qa.setQuestionId(questionId);
                                    }
                                    
                                    Object scoreObj = adj.get("adjustedScore");
                                    if (scoreObj != null) {
                                        Double score = scoreObj instanceof Number
                                                ? ((Number) scoreObj).doubleValue()
                                                : Double.parseDouble(scoreObj.toString());
                                        qa.setAdjustedScore(score);
                                    }
                                    
                                    Object commentObj = adj.get("comment");
                                    if (commentObj != null) {
                                        qa.setComment(commentObj.toString());
                                    }
                                    
                                    adjustments.add(qa);
                                }
                                item.setQuestionAdjustments(adjustments);
                            }
                        }
                    } catch (Exception e) {
                        logger.debug("[loadReviewHistory] 解析调整分数失败: {}", e.getMessage());
                    }
                    
                    history.add(item);
                }
            }
            
            return history;
        } catch (Exception e) {
            logger.warn("[loadReviewHistory] 加载复核历史失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 获取提交的复核历史记录
     */
    @Transactional(readOnly = true)
    public List<TeacherReviewResponse.ReviewHistoryItem> getReviewHistory(Long submissionId) {
        if (submissionId == null) {
            throw new IllegalArgumentException("submissionId不能为空");
        }
        
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("提交记录不存在"));
        
        return loadReviewHistory(submissionId);
    }

    private List<StudentAnswer> resolveTargetAnswers(Long submissionId, List<Long> answerIds) {
        List<StudentAnswer> answers;
        if (answerIds != null && !answerIds.isEmpty()) {
            answers = new ArrayList<>();
            for (Long answerId : answerIds) {
                if (answerId == null) {
                    continue;
                }
                studentAnswerRepository.findById(answerId).ifPresent(ans -> {
                    if (ans.getSubmission().getId().equals(submissionId)) {
                        answers.add(ans);
                    }
                });
            }
        } else {
            answers = studentAnswerRepository.findBySubmissionId(submissionId);
        }
        return answers.stream()
                .filter(ans -> ans.getQuestion() != null
                        && (ans.getQuestion().getType() == Question.QuestionType.SHORT_ANSWER
                        || ans.getQuestion().getType() == Question.QuestionType.FILL_IN_BLANK))
                .collect(Collectors.toList());
    }

    private List<Map<String, Object>> buildScoringPoints(Map<String, Double> criteria) {
        return criteria.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("point", entry.getKey());
                    item.put("weight", entry.getValue());
                    return item;
                })
                .collect(Collectors.toList());
    }

    private Map<String, Double> buildObjectiveScores(Long submissionId) {
        List<StudentAnswer> answers = studentAnswerRepository.findBySubmissionId(submissionId);
        Map<String, Double> objectiveScores = new HashMap<>();
        for (StudentAnswer answer : answers) {
            if (answer.getScore() == null || answer.getQuestion() == null) {
                continue;
            }
            Question.QuestionType type = answer.getQuestion().getType();
            if (type == Question.QuestionType.SINGLE_CHOICE
                    || type == Question.QuestionType.MULTI_CHOICE
                    || type == Question.QuestionType.FILL_IN_BLANK) {
                objectiveScores.merge(type.name(), answer.getScore().doubleValue(), Double::sum);
            }
        }
        return objectiveScores;
    }

    private Map<String, Double> extractScores(AiGradingResult gradingResult) throws Exception {
        String json = gradingResult.getResultJson();
        if (json == null || json.isBlank()) {
            return null;
        }
        
        try {
            // 首先尝试作为简单的 Map<String, Double> 解析
            return objectMapper.readValue(json, new TypeReference<Map<String, Double>>() {});
        } catch (Exception e) {
            // 如果失败，尝试作为复杂的 Map<String, Object> 解析，然后提取数值字段
            logger.debug("[extractScores] 简单解析失败，尝试复杂解析: {}", e.getMessage());
            try {
                Map<String, Object> complexData = objectMapper.readValue(
                        json, 
                        new TypeReference<Map<String, Object>>() {});
                
                Map<String, Double> scores = new LinkedHashMap<>();
                for (Map.Entry<String, Object> entry : complexData.entrySet()) {
                    String key = entry.getKey();
                    Object value = entry.getValue();
                    
                    // 跳过非数值字段（如 files, questions 等数组或对象）
                    if (value == null) {
                        continue;
                    }
                    
                    // 跳过数组和对象类型
                    if (value instanceof List || value instanceof Map) {
                        logger.debug("[extractScores] 跳过非数值字段: {} (类型: {})", key, value.getClass().getSimpleName());
                        continue;
                    }
                    
                    // 只提取数值类型的字段（TOTAL, c1-c6 等）
                    if (value instanceof Number) {
                        scores.put(key, ((Number) value).doubleValue());
                    } else if (key.equals("TOTAL") || key.matches("^c[1-6]$")) {
                        // 如果是预期的分数字段，尝试转换
                        try {
                            if (value instanceof String) {
                                scores.put(key, Double.parseDouble((String) value));
                            }
                        } catch (NumberFormatException ignored) {
                            // 忽略无法转换的值
                            logger.debug("[extractScores] 无法转换字段 {} 的值: {}", key, value);
                        }
                    }
                }
                
                return scores.isEmpty() ? null : scores;
            } catch (Exception e2) {
                logger.warn("[extractScores] 复杂解析也失败: {}", e2.getMessage());
                return null;
            }
        }
    }

    private Map<String, Double> parseScores(String json) throws Exception {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Double>>() {});
        } catch (Exception e) {
            logger.debug("[parseScores] 解析失败，尝试兼容复杂结构: {}", e.getMessage());
            try {
                Map<String, Object> complexData = objectMapper.readValue(
                        json,
                        new TypeReference<Map<String, Object>>() {});
                Map<String, Double> flattened = new LinkedHashMap<>();
                extractNumericValues(complexData, flattened);
                return flattened.isEmpty() ? null : flattened;
            } catch (Exception e2) {
                logger.debug("[parseScores] 复杂结构解析失败: {}", e2.getMessage());
                return null;
            }
        }
    }

    private void extractNumericValues(Map<String, Object> source, Map<String, Double> target) {
        if (source == null || target == null) {
            return;
        }
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (value == null) {
                continue;
            }
            if (value instanceof Number) {
                target.put(key, ((Number) value).doubleValue());
            } else if (value instanceof String) {
                try {
                    target.put(key, Double.parseDouble((String) value));
                } catch (NumberFormatException ignored) {
                    logger.debug("[extractNumericValues] 无法解析字段 {} 的值: {}", key, value);
                }
            } else if (value instanceof Map<?, ?> nestedMap) {
                // 对特殊字段（如 totalAdjustedScores、manualGrading）展开子项
                Map<String, Object> nested = new LinkedHashMap<>();
                for (Map.Entry<?, ?> nestedEntry : nestedMap.entrySet()) {
                    Object nestedKeyObj = nestedEntry.getKey();
                    if (nestedKeyObj != null) {
                        nested.put(nestedKeyObj.toString(), nestedEntry.getValue());
                    }
                }
                extractNumericValues(nested, target);
            } else {
                logger.debug("[extractNumericValues] 跳过非数值字段: {} (类型: {})", key, value.getClass().getSimpleName());
            }
        }
    }

    /**
     * 批量重跑题目批改
     * 重新批改已批改过的题目，保留历史记录，更新分数，并发送通知
     */
    @Transactional
    public BatchRerunResponse batchRerunQuestions(Long taskId, BatchRerunRequest request) throws Exception {
        logger.info("[batchRerunQuestions] ========== 开始批量重跑题目批改 ==========");
        logger.info("[batchRerunQuestions] taskId={}, studentIds={}, questionIds={}, reason={}", 
                taskId, 
                request != null ? request.getStudentIds() : "null",
                request != null ? request.getQuestionIds() : "null",
                request != null ? request.getReason() : "null");
        
        if (taskId == null) {
            throw new IllegalArgumentException("taskId不能为空");
        }
        
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("任务不存在"));
        
        List<Submission> submissions = submissionRepository.findByTaskId(taskId);
        if (submissions.isEmpty()) {
            throw new IllegalArgumentException("该任务没有提交记录");
        }
        
        Set<Long> targetStudents = request != null && request.getStudentIds() != null
                ? new HashSet<>(request.getStudentIds())
                : null;
        Set<Long> targetQuestions = request != null && request.getQuestionIds() != null
                ? new HashSet<>(request.getQuestionIds())
                : null;
        
        // 查找目标学生答案（只查找已批改过的主观题）
        // 主观题包括：SHORT_ANSWER（简答题）和 FILL_IN_BLANK（填空题）
        List<StudentAnswer> targetAnswers = submissions.stream()
                .filter(sub -> sub.getStudent() != null) // 确保学生不为空
                .filter(sub -> targetStudents == null ||
                        targetStudents.contains(sub.getStudent().getStudentId()))
                .filter(sub -> sub.getStudentAnswers() != null && !sub.getStudentAnswers().isEmpty()) // 确保答案列表不为空
                .flatMap(sub -> sub.getStudentAnswers().stream())
                .filter(ans -> ans.getQuestion() != null &&
                        (ans.getQuestion().getType() == Question.QuestionType.SHORT_ANSWER
                        || ans.getQuestion().getType() == Question.QuestionType.FILL_IN_BLANK))
                .filter(ans -> targetQuestions == null ||
                        targetQuestions.contains(ans.getQuestion().getId()))
                .filter(ans -> ans.getScore() != null) // 只重跑已批改的题目
                .collect(Collectors.toList());
        
        if (targetAnswers.isEmpty()) {
            throw new IllegalArgumentException("未找到符合条件的目标题目（必须是已批改的主观题）");
        }
        
        BatchRerunResponse response = new BatchRerunResponse();
        response.setTaskId(taskId);
        response.setTotalTargets(targetAnswers.size());
        
        // 准备批改请求
        SingleQuestionAiRequest singleRequest = new SingleQuestionAiRequest();
        if (request != null) {
            singleRequest.setMaxScore(request.getMaxScore());
            singleRequest.setScoringPoints(request.getScoringPoints());
        }
        
        // 按提交分组，用于后续创建通知和保留历史记录
        Map<Long, List<StudentAnswer>> answersBySubmission = targetAnswers.stream()
                .filter(ans -> ans != null && ans.getSubmission() != null)
                .collect(Collectors.groupingBy(ans -> ans.getSubmission().getId()));
        
        // 批量重跑
        for (StudentAnswer answer : targetAnswers) {
            if (answer == null || answer.getQuestion() == null) {
                logger.warn("[batchRerunQuestions] 跳过无效的答案记录");
                continue;
            }
            
            try {
                // 1. 保留历史记录：将当前评分结果保存为历史
                saveHistoryRecord(answer);
                
                // 2. 重新批改
                SingleQuestionAiResponse rerunResponse = questionAiGradingService.gradeSingleAnswer(
                        answer.getId(), singleRequest);
                
                if (rerunResponse == null) {
                    throw new IllegalStateException("AI批改服务返回空结果");
                }
                
                // 3. 更新学生答案分数（gradeSingleAnswer已经更新了，这里确保一下）
                answer.setScore(BigDecimal.valueOf(rerunResponse.getScore()));
                answer.setCorrect(rerunResponse.getCorrect());
                answer.setAiPendingReview(Boolean.TRUE); // 标记为待复核
                studentAnswerRepository.save(answer);
                
                response.setRerunCount(response.getRerunCount() + 1);
                logger.info("[batchRerunQuestions] 成功重跑 studentAnswerId={}, questionId={}, 新分数={}", 
                        answer.getId(), 
                        answer.getQuestion() != null ? answer.getQuestion().getId() : "null",
                        rerunResponse.getScore());
            } catch (Exception ex) {
                logger.error("[batchRerunQuestions] 重跑失败 studentAnswerId={}, error={}", 
                        answer.getId(), ex.getMessage(), ex);
                response.addFailure(answer.getId(), ex.getMessage());
            }
        }
        
        // 4. 更新提交的总分和AI评分结果
        for (Map.Entry<Long, List<StudentAnswer>> entry : answersBySubmission.entrySet()) {
            Long submissionId = entry.getKey();
            List<StudentAnswer> answers = entry.getValue();
            
            Submission submission = submissionRepository.findById(submissionId).orElse(null);
            if (submission == null) {
                logger.warn("[batchRerunQuestions] 未找到提交记录, submissionId={}", submissionId);
                continue;
            }
            
                // 重新计算总分
            BigDecimal totalScore = answers.stream()
                        .filter(ans -> ans.getScore() != null)
                        .reduce(BigDecimal.ZERO, 
                                (sum, ans) -> sum.add(ans.getScore()), 
                                BigDecimal::add);
            
            // 加上其他未重跑的题目的分数
            List<StudentAnswer> allAnswers = studentAnswerRepository.findBySubmissionId(submissionId);
            if (allAnswers != null && !allAnswers.isEmpty()) {
                BigDecimal otherScores = allAnswers.stream()
                        .filter(ans -> !answers.contains(ans) && ans.getScore() != null)
                        .reduce(BigDecimal.ZERO, 
                                (sum, ans) -> sum.add(ans.getScore()), 
                                BigDecimal::add);
                totalScore = totalScore.add(otherScores);
            }
            
                submission.setGrade(totalScore);
                submissionRepository.save(submission);
            
            // 更新或创建AI评分结果记录
            List<AiGradingResult> existingResults = aiGradingResultRepository
                    .findBySubmissionIdOrderByCreatedAtAsc(submissionId);
            
            AiGradingResult latestResult;
            if (!existingResults.isEmpty()) {
                latestResult = existingResults.get(existingResults.size() - 1);
            } else {
                latestResult = new AiGradingResult();
                latestResult.setSubmission(submission);
            }
            
            // 更新结果JSON（包含重跑后的分数）
            Map<String, Double> scoreMap = new LinkedHashMap<>();
            for (StudentAnswer ans : answers) {
                if (ans.getQuestion() != null && ans.getScore() != null) {
                    String key = "Q" + ans.getQuestion().getId();
                    scoreMap.put(key, ans.getScore().doubleValue());
                }
            }
            scoreMap.put("TOTAL", totalScore.doubleValue());
            
            try {
                latestResult.setResultJson(objectMapper.writeValueAsString(scoreMap));
                latestResult.setSummary("批量重跑批改完成，总分：" + totalScore);
                latestResult.setRequiresReview(Boolean.TRUE);
                aiGradingResultRepository.save(latestResult);
            } catch (Exception e) {
                logger.warn("[batchRerunQuestions] 保存AI评分结果失败: {}", e.getMessage());
            }
            
            // 更新提交的反馈信息
            String feedback = submission.getFeedback();
            if (feedback == null || feedback.trim().isEmpty()) {
                feedback = "AI批量重跑批改完成";
            } else if (!feedback.contains("批量重跑")) {
                feedback = feedback + "\nAI批量重跑批改完成";
            }
            submission.setFeedback(feedback);
            submissionRepository.save(submission);
        }
        
        // 5. 发送通知
        boolean sendNotification = request == null || 
                request.getSendNotification() == null || 
                request.getSendNotification();
        if (sendNotification) {
            sendRerunNotifications(task, answersBySubmission, request != null ? request.getReason() : null);
        }
        
        logger.info("[batchRerunQuestions] ========== 批量重跑完成 ==========");
        logger.info("[batchRerunQuestions] 总计: {}, 成功: {}, 失败: {}", 
                response.getTotalTargets(), response.getRerunCount(), response.getFailureCount());
        
        return response;
    }
    
    /**
     * 保存历史记录：将当前的AI评分结果标记为历史版本
     */
    private void saveHistoryRecord(StudentAnswer answer) {
        try {
            Submission submission = answer.getSubmission();
            if (submission == null) {
                return;
            }
            
            // 查找该提交的最新AI评分结果
            List<AiGradingResult> existingResults = aiGradingResultRepository
                    .findBySubmissionIdOrderByCreatedAtDesc(submission.getId());
            
            if (!existingResults.isEmpty()) {
                AiGradingResult latestResult = existingResults.get(0);
                
                // 在summary中标记为历史记录
                String historySummary = "[历史记录-重跑前] " + 
                        (latestResult.getSummary() != null ? latestResult.getSummary() : "AI评分结果");
                if (latestResult.getSummary() == null || 
                        !latestResult.getSummary().startsWith("[历史记录")) {
                    // 创建历史记录副本（通过修改summary来标记）
                    AiGradingResult historyResult = new AiGradingResult();
                    historyResult.setSubmission(latestResult.getSubmission());
                    historyResult.setSummary(historySummary);
                    historyResult.setRequiresReview(latestResult.getRequiresReview());
                    historyResult.setResultJson(latestResult.getResultJson());
                    historyResult.setAdjustedScoresJson(latestResult.getAdjustedScoresJson());
                    historyResult.setReviewerId(latestResult.getReviewerId());
                    historyResult.setTeacherComment(latestResult.getTeacherComment());
                    historyResult.setReviewedAt(latestResult.getReviewedAt());
                    historyResult.setCreatedAt(LocalDateTime.now());
                    aiGradingResultRepository.save(historyResult);
                    
                    logger.debug("[saveHistoryRecord] 已保存历史记录, submissionId={}, resultId={}", 
                            submission.getId(), historyResult.getId());
                }
            }
        } catch (Exception e) {
            logger.warn("[saveHistoryRecord] 保存历史记录失败: {}", e.getMessage());
            // 不抛出异常，继续执行重跑
        }
    }
    
    /**
     * 发送重跑通知
     */
    private void sendRerunNotifications(Task task, 
                                       Map<Long, List<StudentAnswer>> answersBySubmission,
                                       String reason) {
        try {
            String reasonText = reason != null && !reason.trim().isEmpty() 
                    ? "，原因：" + reason 
                    : "";
            
            // 为每个受影响的学生发送通知
            Set<Long> notifiedStudentIds = new HashSet<>();
            for (Map.Entry<Long, List<StudentAnswer>> entry : answersBySubmission.entrySet()) {
                List<StudentAnswer> answers = entry.getValue();
                if (answers.isEmpty()) {
                    continue;
                }
                
                StudentAnswer firstAnswer = answers.get(0);
                if (firstAnswer.getSubmission() == null || 
                        firstAnswer.getSubmission().getStudent() == null) {
                    continue;
                }
                
                Long studentId = firstAnswer.getSubmission().getStudent().getStudentId();
                if (notifiedStudentIds.contains(studentId)) {
                    continue; // 避免重复通知
                }
                
                // 创建学生通知
                Notification studentNotification = new Notification();
                studentNotification.setStudent(firstAnswer.getSubmission().getStudent());
                studentNotification.setTask(task);
                studentNotification.setTitle("题目批改已重新评分");
                studentNotification.setContent(
                        String.format("您的作业「%s」中的部分题目已重新进行AI批改%s，请查看最新评分结果。", 
                                task.getTitle(), reasonText));
                studentNotification.setType(Notification.NotificationType.GRADE_PUBLISHED);
                studentNotification.setStatus(Notification.NotificationStatus.UNREAD);
                notificationRepository.save(studentNotification);
                
                notifiedStudentIds.add(studentId);
                logger.info("[sendRerunNotifications] 已发送通知给学生, studentId={}, notificationId={}", 
                        studentId, studentNotification.getId());
            }
        } catch (Exception e) {
            logger.warn("[sendRerunNotifications] 发送通知失败: {}", e.getMessage());
            // 不抛出异常，通知失败不影响重跑结果
        }
    }
    
    /**
     * 获取提交的批改详情（用于教师批改前查看）
     * 包含所有题目的信息、学生答案、总分等
     */
    @Transactional(readOnly = true)
    public TeacherManualGradingResponse getSubmissionGradingDetail(Long submissionId) throws Exception {
        logger.info("[getSubmissionGradingDetail] 获取提交批改详情, submissionId={}", submissionId);
        
        if (submissionId == null) {
            throw new IllegalArgumentException("submissionId不能为空");
        }
        
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("提交记录不存在"));
        
        TeacherManualGradingResponse response = new TeacherManualGradingResponse();
        response.setSubmissionId(submissionId);
        response.setTotalGrade(submission.getGrade() != null ? submission.getGrade() : BigDecimal.ZERO);
        response.setOverallFeedback(submission.getFeedback());
        
        List<TeacherManualGradingResponse.QuestionGradingResult> questionResults = new ArrayList<>();
        List<StudentAnswer> answers = studentAnswerRepository.findBySubmissionId(submissionId);
        
        if (answers != null && !answers.isEmpty()) {
            BigDecimal totalMaxScore = BigDecimal.ZERO;
            
            for (StudentAnswer answer : answers) {
                if (answer == null || answer.getQuestion() == null) {
                    continue;
                }
                
                TeacherManualGradingResponse.QuestionGradingResult result = 
                        new TeacherManualGradingResponse.QuestionGradingResult();
                
                Question question = answer.getQuestion();
                result.setQuestionId(question.getId());
                result.setStudentAnswerId(answer.getId());
                result.setQuestionType(question.getType() != null ? question.getType().name() : null);
                
                // 提取题目标题
                String questionTitle = extractQuestionTitle(question.getBody());
                result.setQuestionTitle(questionTitle);
                
                // 提取题目总分
                BigDecimal maxScore = extractQuestionMaxScore(question.getBody());
                result.setMaxScore(maxScore);
                totalMaxScore = totalMaxScore.add(maxScore);
                
                // 设置学生答案
                result.setStudentAnswer(answer.getAnswerContent());
                
                // 设置已有分数和反馈
                result.setScore(answer.getScore());
                result.setIsCorrect(answer.getCorrect());
                
                // 设置反馈（优先使用reviewComment，如果没有则使用其他反馈）
                if (answer.getReviewComment() != null && !answer.getReviewComment().trim().isEmpty()) {
                    result.setFeedback(answer.getReviewComment());
                } else if (submission.getFeedback() != null && !submission.getFeedback().trim().isEmpty()) {
                    result.setFeedback(submission.getFeedback());
                }
                
                result.setSuccess(true);
                questionResults.add(result);
            }
            
            // 如果没有设置总分，使用题目总分之和
            if (response.getTotalGrade() == null || response.getTotalGrade().compareTo(BigDecimal.ZERO) == 0) {
                response.setTotalGrade(totalMaxScore);
            }
        }
        
        response.setQuestionResults(questionResults);
        response.setGradedQuestionCount(questionResults.size());
        
        logger.info("[getSubmissionGradingDetail] 获取批改详情完成, submissionId={}, 题目数={}", 
                submissionId, questionResults.size());
        
        return response;
    }

    /**
     * 教师自主批改学生作业
     * 支持按题目批改，支持对已批改的作业进行修改
     */
    @Transactional
    public TeacherManualGradingResponse manualGradeSubmission(Long submissionId,
                                                              TeacherManualGradingRequest request) throws Exception {
        logger.info("[manualGradeSubmission] ========== 开始教师自主批改 ==========");
        logger.info("[manualGradeSubmission] submissionId={}, teacherId={}, questionGradings count={}", 
                submissionId, 
                request != null ? request.getTeacherId() : "null",
                request != null && request.getQuestionGradings() != null ? request.getQuestionGradings().size() : "null");
        
        if (submissionId == null) {
            throw new IllegalArgumentException("submissionId不能为空");
        }
        
        if (request == null) {
            throw new IllegalArgumentException("请求体不能为空");
        }
        
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("提交记录不存在"));
        
        TeacherManualGradingResponse response = new TeacherManualGradingResponse();
        response.setSubmissionId(submissionId);
        response.setTeacherId(request.getTeacherId());
        response.setGradedAt(LocalDateTime.now());
        response.setRemark(request.getRemark());
        response.setSuccess(Boolean.TRUE);
        response.setMessage("批改成功");
        
        List<TeacherManualGradingResponse.QuestionGradingResult> questionResults = new ArrayList<>();
        BigDecimal totalScore = BigDecimal.ZERO;
        int gradedCount = 0;
        
        // 处理按题目批改
        if (request.getQuestionGradings() != null && !request.getQuestionGradings().isEmpty()) {
            List<StudentAnswer> answers = studentAnswerRepository.findBySubmissionId(submissionId);
            if (answers == null || answers.isEmpty()) {
                logger.warn("[manualGradeSubmission] submissionId={} 没有找到学生答案", submissionId);
            } else {
                for (Map<String, Object> grading : request.getQuestionGradings()) {
                    if (grading == null) {
                        continue;
                    }
                    
                    TeacherManualGradingResponse.QuestionGradingResult result =
                            new TeacherManualGradingResponse.QuestionGradingResult();
                    
                    try {
                        Object questionIdObj = grading.get("questionId");
                        Object studentAnswerIdObj = grading.get("studentAnswerId");
                        Object scoreObj = grading.get("score");
                        Object feedbackObj = grading.get("feedback");
                        Object isCorrectObj = grading.get("isCorrect");
                        
                        Long questionId = null;
                        Long studentAnswerId = null;

                        if (questionIdObj != null) {
                            questionId = questionIdObj instanceof Number
                                    ? ((Number) questionIdObj).longValue()
                                    : Long.parseLong(questionIdObj.toString());
                        }
                        if (studentAnswerIdObj != null) {
                            studentAnswerId = studentAnswerIdObj instanceof Number
                                    ? ((Number) studentAnswerIdObj).longValue()
                                    : Long.parseLong(studentAnswerIdObj.toString());
                        }

                        // 查找对应的学生答案
                        StudentAnswer targetAnswer = null;
                        if (studentAnswerId != null) {
                            targetAnswer = studentAnswerRepository.findById(studentAnswerId).orElse(null);
                            if (targetAnswer != null && targetAnswer.getQuestion() != null) {
                                questionId = targetAnswer.getQuestion().getId();
                            }
                        }
                        if (targetAnswer == null && questionId != null) {
                            for (StudentAnswer answer : answers) {
                                if (answer != null && answer.getQuestion() != null &&
                                        answer.getQuestion().getId().equals(questionId)) {
                                    targetAnswer = answer;
                                    break;
                                }
                            }
                        }

                        if (questionId == null) {
                            result.setSuccess(false);
                            result.setErrorMessage("题目ID和学生答案ID不能同时为空");
                            questionResults.add(result);
                            continue;
                        }
                        result.setQuestionId(questionId);

                        if (targetAnswer == null) {
                            result.setSuccess(false);
                            result.setErrorMessage("未找到对应的学生答案");
                            questionResults.add(result);
                            continue;
                        }

                        result.setStudentAnswerId(targetAnswer.getId());
                        
                        // 填充题目信息
                        Question question = targetAnswer.getQuestion();
                        if (question != null) {
                            // 设置题目类型
                            result.setQuestionType(question.getType() != null ? question.getType().name() : null);
                            
                            // 设置题目标题（从body中提取）
                            String questionTitle = extractQuestionTitle(question.getBody());
                            result.setQuestionTitle(questionTitle);
                            
                            // 设置题目总分（从body的JSON中提取maxScore，如果没有则使用默认值）
                            BigDecimal maxScore = extractQuestionMaxScore(question.getBody());
                            result.setMaxScore(maxScore);
                        }
                        
                        // 设置学生答案内容
                        result.setStudentAnswer(targetAnswer.getAnswerContent());
                        
                        // 更新分数
                        if (scoreObj != null) {
                            BigDecimal score = scoreObj instanceof Number
                                    ? BigDecimal.valueOf(((Number) scoreObj).doubleValue())
                                    : new BigDecimal(scoreObj.toString());
                            
                            // 如果是首次批改，保存原始分数
                            if (targetAnswer.getOriginalScore() == null && targetAnswer.getScore() == null) {
                                targetAnswer.setOriginalScore(score);
                            }
                            
                            targetAnswer.setScore(score);
                            result.setScore(score);
                            totalScore = totalScore.add(score);
                            gradedCount++;
                        }
                        
                        // 更新评语
                        if (feedbackObj != null) {
                            String feedback = feedbackObj.toString();
                            // 如果题目是主观题（简答题或填空题），保存到reviewComment
                            Question.QuestionType questionType = targetAnswer.getQuestion().getType();
                            if (questionType == Question.QuestionType.SHORT_ANSWER 
                                    || questionType == Question.QuestionType.FILL_IN_BLANK) {
                                targetAnswer.setReviewComment(feedback);
                            }
                            result.setFeedback(feedback);
                        }
                        
                        // 更新正确性（用于客观题）
                        if (isCorrectObj != null) {
                            Boolean isCorrect = isCorrectObj instanceof Boolean
                                    ? (Boolean) isCorrectObj
                                    : Boolean.parseBoolean(isCorrectObj.toString());
                            targetAnswer.setCorrect(isCorrect);
                            result.setIsCorrect(isCorrect);
                        }
                        
                        // 设置批改人信息
                        if (request.getTeacherId() != null) {
                            targetAnswer.setReviewerId(request.getTeacherId());
                            targetAnswer.setReviewedAt(LocalDateTime.now());
                            targetAnswer.setIsReviewed(Boolean.TRUE);
                        }
                        
                        // 保存学生答案到数据库（无论是否applyToSubmission都要保存）
                        try {
                            targetAnswer = studentAnswerRepository.save(targetAnswer);
                            // 刷新实体以确保ID已生成
                            studentAnswerRepository.flush();
                            result.setSuccess(true);
                            logger.debug("[manualGradeSubmission] 成功保存学生答案, studentAnswerId={}, questionId={}, score={}", 
                                    targetAnswer.getId(), questionId, targetAnswer.getScore());
                        } catch (Exception saveEx) {
                            logger.error("[manualGradeSubmission] 保存学生答案失败, questionId={}, error={}", 
                                    questionId, saveEx.getMessage(), saveEx);
                            throw new RuntimeException("保存学生答案失败: " + saveEx.getMessage(), saveEx);
                        }
                        
                        // 确保在成功批改后也包含题目信息（如果之前没有设置）
                        if (result.getQuestionTitle() == null && question != null) {
                            result.setQuestionTitle(extractQuestionTitle(question.getBody()));
                        }
                        if (result.getMaxScore() == null && question != null) {
                            result.setMaxScore(extractQuestionMaxScore(question.getBody()));
                        }
                        if (result.getStudentAnswer() == null) {
                            result.setStudentAnswer(targetAnswer.getAnswerContent());
                        }
                        if (result.getQuestionType() == null && question != null) {
                            result.setQuestionType(question.getType() != null ? question.getType().name() : null);
                        }
                        
                        logger.info("[manualGradeSubmission] 成功批改题目并保存到数据库, questionId={}, score={}, maxScore={}, studentAnswerId={}", 
                                questionId, result.getScore(), result.getMaxScore(), targetAnswer.getId());
        } catch (Exception e) {
                        logger.error("[manualGradeSubmission] 批改题目失败: {}", e.getMessage(), e);
                        result.setSuccess(false);
                        result.setErrorMessage("批改失败: " + e.getMessage());
                    }
                    
                    questionResults.add(result);
                }
            }
        }
        
        response.setQuestionResults(questionResults);
        response.setGradedQuestionCount(gradedCount);

        boolean hasFailure = questionResults.stream()
                .anyMatch(r -> Boolean.FALSE.equals(r.getSuccess()));
        if (hasFailure) {
            response.setSuccess(Boolean.FALSE);
            response.setMessage("部分题目批改失败，请检查questionResults");
        }
        
        // 如果设置了总体分数，使用总体分数；否则使用题目分数总和
        if (request.getTotalGrade() != null) {
            totalScore = request.getTotalGrade();
        }
        response.setTotalGrade(totalScore);
        
        // 应用批改结果到提交记录
        // 只要有批改操作，就应该更新提交记录（不依赖于applyToSubmission标志）
        if (gradedCount > 0 || request.getTotalGrade() != null) {
            // 如果设置了总体分数，使用总体分数；否则使用题目分数总和
            if (request.getTotalGrade() != null) {
                submission.setGrade(request.getTotalGrade());
                totalScore = request.getTotalGrade();
            } else if (totalScore.compareTo(BigDecimal.ZERO) > 0 || gradedCount > 0) {
                // 重新计算总分（包括所有题目，不仅仅是本次批改的）
                List<StudentAnswer> allAnswers = studentAnswerRepository.findBySubmissionId(submissionId);
                if (allAnswers != null && !allAnswers.isEmpty()) {
                    BigDecimal calculatedTotal = allAnswers.stream()
                            .filter(ans -> ans != null && ans.getScore() != null)
                            .reduce(BigDecimal.ZERO, 
                                    (sum, ans) -> sum.add(ans.getScore()), 
                                    BigDecimal::add);
                    submission.setGrade(calculatedTotal);
                    totalScore = calculatedTotal; // 更新响应中的总分
                    logger.info("[manualGradeSubmission] 重新计算总分, submissionId={}, calculatedTotal={}", 
                            submissionId, calculatedTotal);
                } else {
                    submission.setGrade(totalScore);
                }
            }
            
            // 更新总体反馈
            if (request.getOverallFeedback() != null && !request.getOverallFeedback().trim().isEmpty()) {
                String existingFeedback = submission.getFeedback();
                String newFeedback = "教师批改：" + request.getOverallFeedback();
                if (existingFeedback != null && !existingFeedback.trim().isEmpty()) {
                    submission.setFeedback(existingFeedback + "\n" + newFeedback);
                } else {
                    submission.setFeedback(newFeedback);
                }
            }
            
            // 保存提交记录到数据库（确保保存成功）
            try {
                submission = submissionRepository.save(submission);
                submissionRepository.flush(); // 强制刷新到数据库
                logger.info("[manualGradeSubmission] 已保存批改结果到数据库, submissionId={}, totalScore={}, applyToSubmission={}", 
                        submissionId, submission.getGrade(), request.getApplyToSubmission());
            } catch (Exception saveEx) {
                logger.error("[manualGradeSubmission] 保存提交记录失败, submissionId={}, error={}", 
                        submissionId, saveEx.getMessage(), saveEx);
                throw new RuntimeException("保存提交记录失败: " + saveEx.getMessage(), saveEx);
            }
        } else {
            logger.warn("[manualGradeSubmission] 没有批改任何题目，跳过保存提交记录, submissionId={}", submissionId);
        }
        
        // 创建或更新 AiGradingResult 记录，用于记录教师自主批改信息
        try {
            List<AiGradingResult> existingResults = aiGradingResultRepository
                    .findBySubmissionIdOrderByCreatedAtAsc(submissionId);
            
            AiGradingResult gradingResult;
            if (!existingResults.isEmpty()) {
                // 使用最新的记录
                gradingResult = existingResults.get(existingResults.size() - 1);
            } else {
                // 创建新记录
                gradingResult = new AiGradingResult();
                gradingResult.setSubmission(submission);
            }
            
            // 构建批改结果JSON
            Map<String, Object> gradingData = new LinkedHashMap<>();
            Map<String, Double> questionScores = new LinkedHashMap<>();
            
            // 收集所有题目的分数
            List<StudentAnswer> allAnswers = studentAnswerRepository.findBySubmissionId(submissionId);
            if (allAnswers != null && !allAnswers.isEmpty()) {
                for (StudentAnswer answer : allAnswers) {
                    if (answer != null && answer.getQuestion() != null && answer.getScore() != null) {
                        String key = "Q" + answer.getQuestion().getId();
                        questionScores.put(key, answer.getScore().doubleValue());
                    }
                }
            }
            
            // 添加总分
            BigDecimal finalTotal = submission.getGrade() != null ? submission.getGrade() : totalScore;
            questionScores.put("TOTAL", finalTotal.doubleValue());
            gradingData.put("manualGrading", questionScores);
            
            // 添加批改信息
            if (request.getTeacherId() != null) {
                gradingData.put("teacherId", request.getTeacherId());
            }
            if (request.getOverallFeedback() != null) {
                gradingData.put("overallFeedback", request.getOverallFeedback());
            }
            if (request.getRemark() != null) {
                gradingData.put("remark", request.getRemark());
            }
            
            // 保存到 AiGradingResult
            gradingResult.setResultJson(objectMapper.writeValueAsString(gradingData));
            gradingResult.setSummary("教师自主批改完成，总分：" + finalTotal);
            gradingResult.setRequiresReview(Boolean.FALSE);
            gradingResult.setReviewerId(request.getTeacherId());
            gradingResult.setTeacherComment(request.getOverallFeedback());
            gradingResult.setReviewedAt(LocalDateTime.now());
            
            gradingResult = aiGradingResultRepository.save(gradingResult);
            aiGradingResultRepository.flush(); // 强制刷新到数据库
            logger.info("[manualGradeSubmission] 已保存教师自主批改记录到 ai_grading_results, resultId={}, submissionId={}", 
                    gradingResult.getId(), submissionId);
        } catch (Exception e) {
            logger.error("[manualGradeSubmission] 保存 ai_grading_results 记录失败: {}", e.getMessage(), e);
            // 不抛出异常，不影响主要批改流程（因为主要数据已经保存）
        }
        
        // 更新响应中的总分
        response.setTotalGrade(submission.getGrade() != null ? submission.getGrade() : totalScore);
        
        // 发送通知给学生
        try {
            if (submission.getStudent() != null && submission.getTask() != null) {
                Notification notification = new Notification();
                notification.setStudent(submission.getStudent());
                notification.setTask(submission.getTask());
                notification.setTitle("作业已批改");
                notification.setContent(
                        String.format("您的作业「%s」已被教师批改，请查看批改结果。", 
                                submission.getTask().getTitle()));
                notification.setType(Notification.NotificationType.GRADE_PUBLISHED);
                notification.setStatus(Notification.NotificationStatus.UNREAD);
                notificationRepository.save(notification);
                
                logger.info("[manualGradeSubmission] 已发送通知给学生, studentId={}, notificationId={}", 
                        submission.getStudent().getStudentId(), notification.getId());
            }
        } catch (Exception e) {
            logger.warn("[manualGradeSubmission] 发送通知失败: {}", e.getMessage());
            // 不抛出异常，通知失败不影响批改结果
        }
        
        logger.info("[manualGradeSubmission] ========== 教师自主批改完成 ==========");
        logger.info("[manualGradeSubmission] submissionId={}, 批改题目数={}, 总分={}", 
                submissionId, gradedCount, totalScore);
        
        return response;
    }

    /**
     * 提取题目标题
     */
    private String extractQuestionTitle(String questionBody) {
        if (questionBody == null || questionBody.trim().isEmpty()) {
            return "题目内容为空";
        }
        
        try {
            if (questionBody.trim().startsWith("{")) {
                // JSON格式，尝试提取stem字段
                Map<String, Object> questionData = objectMapper.readValue(
                        questionBody, 
                        new TypeReference<Map<String, Object>>() {});
                if (questionData.containsKey("stem")) {
                    return questionData.get("stem").toString();
                }
                if (questionData.containsKey("title")) {
                    return questionData.get("title").toString();
                }
            }
            // 如果不是JSON格式或没有找到stem，返回原始内容（截取前100个字符）
            if (questionBody.length() > 100) {
                return questionBody.substring(0, 100) + "...";
            }
            return questionBody;
        } catch (Exception e) {
            logger.debug("[extractQuestionTitle] 解析题目标题失败: {}", e.getMessage());
            // 解析失败时返回原始内容（截取前100个字符）
            if (questionBody.length() > 100) {
                return questionBody.substring(0, 100) + "...";
            }
            return questionBody;
        }
    }

    /**
     * 提取题目总分（满分）
     */
    private BigDecimal extractQuestionMaxScore(String questionBody) {
        if (questionBody == null || questionBody.trim().isEmpty()) {
            return BigDecimal.valueOf(10.0); // 默认10分
        }
        
        try {
            if (questionBody.trim().startsWith("{")) {
                // JSON格式，尝试提取maxScore或score字段
                Map<String, Object> questionData = objectMapper.readValue(
                        questionBody, 
                        new TypeReference<Map<String, Object>>() {});
                
                if (questionData.containsKey("maxScore")) {
                    Object maxScoreObj = questionData.get("maxScore");
                    if (maxScoreObj instanceof Number) {
                        return BigDecimal.valueOf(((Number) maxScoreObj).doubleValue());
                    } else if (maxScoreObj instanceof String) {
                        return new BigDecimal((String) maxScoreObj);
                    }
                }
                
                if (questionData.containsKey("score")) {
                    Object scoreObj = questionData.get("score");
                    if (scoreObj instanceof Number) {
                        return BigDecimal.valueOf(((Number) scoreObj).doubleValue());
                    } else if (scoreObj instanceof String) {
                        return new BigDecimal((String) scoreObj);
                    }
                }
            }
            // 如果没有找到，返回默认值10分
            return BigDecimal.valueOf(10.0);
        } catch (Exception e) {
            logger.debug("[extractQuestionMaxScore] 解析题目总分失败: {}", e.getMessage());
            return BigDecimal.valueOf(10.0); // 默认10分
        }
    }

    /**
     * 批量教师自主批改学生作业
     * 支持一次批改多个学生的作业
     */
    @Transactional
    public BatchManualGradingResponse batchManualGradeSubmissions(Long taskId,
                                                                  BatchManualGradingRequest request) throws Exception {
        logger.info("[batchManualGradeSubmissions] ========== 开始批量教师自主批改 ==========");
        logger.info("[batchManualGradeSubmissions] taskId={}, teacherId={}, submissionIds count={}", 
                taskId, 
                request != null ? request.getTeacherId() : "null",
                request != null && request.getSubmissionIds() != null ? request.getSubmissionIds().size() : "null");
        
        if (taskId == null) {
            throw new IllegalArgumentException("taskId不能为空");
        }
        
        if (request == null) {
            throw new IllegalArgumentException("请求体不能为空");
        }
        
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("任务不存在"));
        
        List<Long> submissionIds = request.getSubmissionIds();
        if (submissionIds == null || submissionIds.isEmpty()) {
            // 如果没有指定提交ID，则批改该任务下所有未批改的提交
            List<Submission> allSubmissions = submissionRepository.findByTaskId(taskId);
            submissionIds = allSubmissions.stream()
                    .filter(sub -> sub.getGrade() == null) // 只批改未批改的
                    .map(Submission::getId)
                    .collect(Collectors.toList());
        }
        
        if (submissionIds.isEmpty()) {
            throw new IllegalArgumentException("没有找到需要批改的提交记录");
        }
        
        BatchManualGradingResponse response = new BatchManualGradingResponse();
        response.setTotalSubmissions(submissionIds.size());
        response.setRemark(request.getRemark());
        
        List<BatchManualGradingResponse.GradingResult> results = new ArrayList<>();
        int successCount = 0;
        int failureCount = 0;
        
        // 构建提交ID到配置的映射
        Map<Long, Map<String, Object>> configMap = new HashMap<>();
        if (request.getGradingConfigs() != null) {
            for (Map<String, Object> config : request.getGradingConfigs()) {
                if (config != null && config.containsKey("submissionId")) {
                    Object submissionIdObj = config.get("submissionId");
                    if (submissionIdObj != null) {
                        Long configSubmissionId = submissionIdObj instanceof Number
                                ? ((Number) submissionIdObj).longValue()
                                : Long.parseLong(submissionIdObj.toString());
                        configMap.put(configSubmissionId, config);
                    }
                }
            }
        }
        
        // 批量批改
        for (Long submissionId : submissionIds) {
            BatchManualGradingResponse.GradingResult result = 
                    new BatchManualGradingResponse.GradingResult();
            result.setSubmissionId(submissionId);
            
            try {
                // 构建单个批改请求
                TeacherManualGradingRequest gradingRequest = new TeacherManualGradingRequest();
                gradingRequest.setTeacherId(request.getTeacherId());
                gradingRequest.setApplyToSubmission(request.getApplyToSubmission());
                
                // 如果有配置，使用配置；否则使用默认值
                Map<String, Object> config = configMap.get(submissionId);
                if (config != null) {
                    Object totalGradeObj = config.get("totalGrade");
                    if (totalGradeObj != null) {
                        BigDecimal totalGrade = totalGradeObj instanceof Number
                                ? BigDecimal.valueOf(((Number) totalGradeObj).doubleValue())
                                : new BigDecimal(totalGradeObj.toString());
                        gradingRequest.setTotalGrade(totalGrade);
                    }
                    
                    Object feedbackObj = config.get("overallFeedback");
                    if (feedbackObj != null) {
                        gradingRequest.setOverallFeedback(feedbackObj.toString());
                    }
                    
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> questionGradings = 
                            (List<Map<String, Object>>) config.get("questionGradings");
                    gradingRequest.setQuestionGradings(questionGradings);
                }
                
                // 执行批改
                TeacherManualGradingResponse gradingResponse = 
                        manualGradeSubmission(submissionId, gradingRequest);
                
                result.setSuccess(true);
                result.setGradingResponse(gradingResponse);
                successCount++;
                
                logger.info("[batchManualGradeSubmissions] 成功批改, submissionId={}", submissionId);
            } catch (Exception e) {
                logger.error("[batchManualGradeSubmissions] 批改失败, submissionId={}, error={}", 
                        submissionId, e.getMessage(), e);
                result.setSuccess(false);
                result.setErrorMessage("批改失败: " + e.getMessage());
                failureCount++;
            }
            
            results.add(result);
        }
        
        response.setResults(results);
        response.setSuccessCount(successCount);
        response.setFailureCount(failureCount);
        
        logger.info("[batchManualGradeSubmissions] ========== 批量教师自主批改完成 ==========");
        logger.info("[batchManualGradeSubmissions] 总计: {}, 成功: {}, 失败: {}", 
                response.getTotalSubmissions(), successCount, failureCount);
        
        return response;
    }
}


