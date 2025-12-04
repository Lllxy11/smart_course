package com.example.smartlearn.service.ai;

import com.example.smartlearn.dto.response.QuizAiResultResponse;
import com.example.smartlearn.model.AiGradingResult;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.StudentAnswer;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.repository.AiGradingResultRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class QuizAiResultService {

    private final SubmissionRepository submissionRepository;
    private final AiGradingResultRepository aiGradingResultRepository;
    private final TaskRepository taskRepository;
    private final ObjectMapper objectMapper;

    public QuizAiResultService(SubmissionRepository submissionRepository,
                               AiGradingResultRepository aiGradingResultRepository,
                               TaskRepository taskRepository,
                               ObjectMapper objectMapper) {
        this.submissionRepository = submissionRepository;
        this.aiGradingResultRepository = aiGradingResultRepository;
        this.taskRepository = taskRepository;
        this.objectMapper = objectMapper;
    }

    public QuizAiResultResponse getQuizResults(Long quizId,
                                               Long studentId,
                                               Long questionId) {
        if (quizId == null) {
            throw new IllegalArgumentException("quizId不能为空");
        }
        List<Submission> submissions = resolveQuizSubmissions(quizId);
        if (submissions.isEmpty()) {
            throw new IllegalArgumentException("该测验不存在或没有提交记录");
        }

        if (studentId != null) {
            submissions = submissions.stream()
                    .filter(sub -> sub.getStudent() != null &&
                            studentId.equals(sub.getStudent().getStudentId()))
                    .collect(Collectors.toList());
        }

        List<QuizAiResultResponse.StudentQuizResult> studentResults = new ArrayList<>();
        for (Submission submission : submissions) {
            // 检查学生信息是否存在
            if (submission.getStudent() == null) {
                continue; // 跳过没有学生信息的提交
            }
            
            QuizAiResultResponse.StudentQuizResult result = new QuizAiResultResponse.StudentQuizResult();
            result.setStudentId(submission.getStudent().getStudentId());
            result.setStudentName(submission.getStudent().getStudentName());

            // 检查答案列表是否存在
            List<StudentAnswer> answers = submission.getStudentAnswers();
            List<QuizAiResultResponse.QuestionAiResult> questionResults;
            if (answers != null && !answers.isEmpty()) {
                questionResults = answers.stream()
                        .filter(ans -> ans != null && ans.getQuestion() != null)
                    .filter(ans -> questionId == null || questionId.equals(ans.getQuestion().getId()))
                    .map(this::mapAnswer)
                    .collect(Collectors.toList());
            } else {
                questionResults = new ArrayList<>(); // 如果没有答案，返回空列表
            }
            result.setQuestions(questionResults);
            studentResults.add(result);
        }

        QuizAiResultResponse response = new QuizAiResultResponse();
        response.setQuizId(quizId);
        response.setStudents(studentResults);
        return response;
    }

    private List<Submission> resolveQuizSubmissions(Long quizId) {
        // 优先根据 quizId 找到对应的任务集合
        List<Task> quizTasks = taskRepository.findByQuizId(quizId);
        if (quizTasks != null && !quizTasks.isEmpty()) {
            List<Long> taskIds = quizTasks.stream()
                    .map(Task::getId)
                    .collect(Collectors.toList());
            return submissionRepository.findByTaskIdIn(taskIds);
        }
        // 兼容旧版本：如果没有 Task 关联该 quizId，则把 quizId 当作 taskId 处理
        return submissionRepository.findByTaskId(quizId);
    }

    private QuizAiResultResponse.QuestionAiResult mapAnswer(StudentAnswer answer) {
        if (answer == null) {
            return null; // 防止空指针
        }
        
        QuizAiResultResponse.QuestionAiResult dto = new QuizAiResultResponse.QuestionAiResult();
        dto.setStudentAnswerId(answer.getId());
        
        if (answer.getQuestion() != null) {
            dto.setQuestionId(answer.getQuestion().getId());
            String title = answer.getQuestion().getBody();
            if (title != null && title.length() > 60) {
                title = title.substring(0, 60) + "...";
            }
            dto.setQuestionTitle(title);
            
            // 如果是主观题，查询复核信息
            // 主观题包括：SHORT_ANSWER（简答题）和 FILL_IN_BLANK（填空题）
            Question.QuestionType questionType = answer.getQuestion().getType();
            if (questionType == Question.QuestionType.SHORT_ANSWER 
                    || questionType == Question.QuestionType.FILL_IN_BLANK) {
                try {
                    QuizAiResultResponse.SubjectiveReviewInfo reviewInfo = 
                            getSubjectiveReviewInfo(answer.getSubmission(), answer.getQuestion().getId());
                    dto.setReviewInfo(reviewInfo);
                } catch (Exception e) {
                    // 查询复核信息失败不影响其他信息
                    org.slf4j.LoggerFactory.getLogger(QuizAiResultService.class)
                            .warn("获取主观题复核信息失败: {}", e.getMessage());
                }
            }
        }
        
        dto.setScore(toDouble(answer.getScore()));
        dto.setCorrect(answer.getCorrect());
        
        // 安全地获取反馈信息
        try {
            Submission submission = answer.getSubmission();
            dto.setFeedback(submission != null ? submission.getFeedback() : null);
        } catch (Exception e) {
            dto.setFeedback(null);
        }
        
        dto.setPendingReview(Boolean.TRUE.equals(answer.getAiPendingReview()));
        return dto;
    }

    /**
     * 获取主观题复核信息
     */
    private QuizAiResultResponse.SubjectiveReviewInfo getSubjectiveReviewInfo(
            Submission submission, Long questionId) {
        if (submission == null) {
            return null;
        }
        
        try {
            // 查询该提交的AI评分结果
            List<AiGradingResult> results = aiGradingResultRepository
                    .findBySubmissionIdOrderByCreatedAtDesc(submission.getId());
            
            if (results.isEmpty()) {
                return null;
            }
            
            // 取最新的评分结果
            AiGradingResult latestResult = results.get(0);
            
            QuizAiResultResponse.SubjectiveReviewInfo reviewInfo = 
                    new QuizAiResultResponse.SubjectiveReviewInfo();
            reviewInfo.setRequiresReview(latestResult.getRequiresReview());
            reviewInfo.setReviewerId(latestResult.getReviewerId());
            reviewInfo.setReviewComment(latestResult.getTeacherComment());
            reviewInfo.setReviewedAt(latestResult.getReviewedAt());
            reviewInfo.setAiGradingResultId(latestResult.getId());
            
            // 尝试从 adjustedScoresJson 中提取该题目的调整分数
            if (latestResult.getAdjustedScoresJson() != null && 
                    !latestResult.getAdjustedScoresJson().trim().isEmpty()) {
                try {
                    Map<String, Object> adjustmentData = objectMapper.readValue(
                            latestResult.getAdjustedScoresJson(),
                            new TypeReference<Map<String, Object>>() {});
                    
                    // 尝试从 questionAdjustments 中查找该题目的调整分数
                    if (adjustmentData.containsKey("questionAdjustments")) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> questionAdjustments = 
                                (List<Map<String, Object>>) adjustmentData.get("questionAdjustments");
                        for (Map<String, Object> adjustment : questionAdjustments) {
                            Object adjQuestionIdObj = adjustment.get("questionId");
                            if (adjQuestionIdObj != null) {
                                Long adjQuestionId = adjQuestionIdObj instanceof Number
                                        ? ((Number) adjQuestionIdObj).longValue()
                                        : Long.parseLong(adjQuestionIdObj.toString());
                                if (adjQuestionId.equals(questionId)) {
                                    Object adjustedScoreObj = adjustment.get("adjustedScore");
                                    if (adjustedScoreObj != null) {
                                        Double adjustedScore = adjustedScoreObj instanceof Number
                                                ? ((Number) adjustedScoreObj).doubleValue()
                                                : Double.parseDouble(adjustedScoreObj.toString());
                                        reviewInfo.setAdjustedScore(adjustedScore);
                                    }
                                    break;
                                }
                            }
                        }
                    }
                    
                    // 如果没有找到题目级别的调整，尝试从 totalAdjustedScores 中提取
                    if (reviewInfo.getAdjustedScore() == null && 
                            adjustmentData.containsKey("totalAdjustedScores")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Double> totalScores = 
                                (Map<String, Double>) adjustmentData.get("totalAdjustedScores");
                        // 如果只有一个题目，可以使用 TOTAL 分数
                        if (totalScores != null && totalScores.containsKey("TOTAL")) {
                            reviewInfo.setAdjustedScore(totalScores.get("TOTAL"));
                        }
                    }
                } catch (Exception e) {
                    // 解析失败不影响其他信息
                }
            }
            
            return reviewInfo;
        } catch (Exception e) {
            // 查询失败时返回 null，不影响其他功能
            return null;
        }
    }

    private Double toDouble(BigDecimal grade) {
        return grade == null ? null : grade.doubleValue();
    }
}















