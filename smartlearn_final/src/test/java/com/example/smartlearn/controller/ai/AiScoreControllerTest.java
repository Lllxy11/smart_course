package com.example.smartlearn.controller.ai;

import com.example.smartlearn.dto.request.*;
import com.example.smartlearn.dto.response.*;
import com.example.smartlearn.service.ai.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * AI评分控制器单元测试
 * 测试接口：
 * 1. 自动批改客观题 - POST /api/ai-score/task
 * 2. 主观题AI辅助批改 - POST /api/ai-score/submission/{submissionId}/subjective
 * 3. 教师复核/二次批改 - PUT /api/ai-score/result/{resultId}/review
 * 4. 查询提交AI评分 - GET /api/ai-score/submission/{submissionId}
 * 
 * Note: @MockBean is deprecated in Spring Boot 3.4.0 but is still the recommended way
 * to mock beans in @WebMvcTest. The deprecation is for future API changes.
 */
@WebMvcTest(controllers = AiScoreController.class,
        excludeAutoConfiguration = {org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class})
@DisplayName("AI评分控制器测试")
@SuppressWarnings("deprecation")
class AiScoreControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private IntelligentGradingService intelligentGradingService;

    // These services are required by AiScoreController even if not directly used in current tests
    @MockBean
    @SuppressWarnings("unused")
    private QuestionAiGradingService questionAiGradingService;

    @MockBean
    @SuppressWarnings("unused")
    private TaskQuestionAiService taskQuestionAiService;

    @MockBean
    @SuppressWarnings("unused")
    private QuizAiResultService quizAiResultService;

    @MockBean
    private DocBasedAiGradingService docBasedAiGradingService;

    @MockBean
    @SuppressWarnings("unused")
    private com.example.smartlearn.service.teacher.ReportAiScoreService reportAiScoreService;

    private Long testTaskId;
    private Long testSubmissionId;
    private Long testResultId;

    @BeforeEach
    void setUp() {
        testTaskId = 1L;
        testSubmissionId = 100L;
        testResultId = 300L;
    }

    // ========== 测试1: 自动批改客观题 ==========
    @Test
    @DisplayName("测试1: 自动批改客观题 - 成功")
    void testAiScoreTask_Success() throws Exception {
        // 准备测试数据
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("taskId", testTaskId);
        requestBody.put("studentIds", Arrays.asList(1L, 2L));
        requestBody.put("maxScore", 10.0);

        DocBasedAiResponse mockResponse = new DocBasedAiResponse();
        mockResponse.setTaskId(testTaskId);
        mockResponse.setAnalyzedSubmissions(2);
        mockResponse.setParsedQuestions(10);
        mockResponse.setGradedQuestions(10);

        when(docBasedAiGradingService.gradeTaskDocuments(eq(testTaskId), any(BatchQuestionAiRequest.class)))
                .thenReturn(mockResponse);

        // 执行请求
        mockMvc.perform(post("/api/ai-score/task")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(testTaskId))
                .andExpect(jsonPath("$.analyzedSubmissions").value(2))
                .andExpect(jsonPath("$.gradedQuestions").value(10));

        verify(docBasedAiGradingService, times(1))
                .gradeTaskDocuments(eq(testTaskId), any(BatchQuestionAiRequest.class));
    }

    @Test
    @DisplayName("测试1: 自动批改客观题 - 参数错误")
    void testAiScoreTask_InvalidParameter() throws Exception {
        Map<String, Object> requestBody = new HashMap<>();
        // 缺少taskId

        mockMvc.perform(post("/api/ai-score/task")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestBody)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("测试1: 自动批改客观题 - 任务不存在")
    void testAiScoreTask_TaskNotFound() throws Exception {
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("taskId", 999L);

        when(docBasedAiGradingService.gradeTaskDocuments(anyLong(), any(BatchQuestionAiRequest.class)))
                .thenThrow(new IllegalArgumentException("该任务没有提交记录"));

        mockMvc.perform(post("/api/ai-score/task")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestBody)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("该任务没有提交记录"));
    }

    // ========== 测试2: 主观题AI辅助批改 ==========
    @Test
    @DisplayName("测试2: 主观题AI辅助批改 - 成功")
    void testAiScoreSubmission_Success() throws Exception {
        SubjectiveGradingRequest request = new SubjectiveGradingRequest();
        Map<String, Double> criteria = new HashMap<>();
        criteria.put("逻辑", 0.4);
        criteria.put("表达", 0.3);
        criteria.put("内容", 0.3);
        request.setCriteria(criteria);
        request.setRequireReview(true);
        request.setApplyResult(true);

        SubjectiveGradingResponse mockResponse = new SubjectiveGradingResponse();
        mockResponse.setSubmissionId(testSubmissionId);
        mockResponse.setAiGradingResultId(1L);
        Map<String, Double> scores = new HashMap<>();
        scores.put("Q1", 8.5);
        scores.put("Q2", 9.0);
        mockResponse.setSubjectiveScores(scores);
        mockResponse.setAiSummary("整体表现良好");
        mockResponse.setRequiresTeacherReview(true);
        mockResponse.setAppliedToSubmission(true);

        when(intelligentGradingService.assistSubjectiveReview(eq(testSubmissionId), any(SubjectiveGradingRequest.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/ai-score/submission/{submissionId}/subjective", testSubmissionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submissionId").value(testSubmissionId))
                .andExpect(jsonPath("$.subjectiveScores.Q1").value(8.5))
                .andExpect(jsonPath("$.requiresTeacherReview").value(true));

        verify(intelligentGradingService, times(1))
                .assistSubjectiveReview(eq(testSubmissionId), any(SubjectiveGradingRequest.class));
    }

    @Test
    @DisplayName("测试2: 主观题AI辅助批改 - 提交不存在")
    void testAiScoreSubmission_SubmissionNotFound() throws Exception {
        SubjectiveGradingRequest request = new SubjectiveGradingRequest();
        request.setCriteria(new HashMap<>());

        when(intelligentGradingService.assistSubjectiveReview(anyLong(), any(SubjectiveGradingRequest.class)))
                .thenThrow(new IllegalArgumentException("提交记录不存在"));

        mockMvc.perform(post("/api/ai-score/submission/{submissionId}/subjective", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("提交记录不存在"));
    }

    @Test
    @DisplayName("测试2: 主观题AI辅助批改 - 评分维度为空")
    void testAiScoreSubmission_EmptyCriteria() throws Exception {
        SubjectiveGradingRequest request = new SubjectiveGradingRequest();
        request.setCriteria(new HashMap<>());

        when(intelligentGradingService.assistSubjectiveReview(anyLong(), any(SubjectiveGradingRequest.class)))
                .thenThrow(new IllegalArgumentException("评分维度不能为空"));

        mockMvc.perform(post("/api/ai-score/submission/{submissionId}/subjective", testSubmissionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("评分维度不能为空"));
    }

    // ========== 测试3: 教师复核/二次批改 ==========
    @Test
    @DisplayName("测试3: 教师复核/二次批改 - 成功")
    void testReviewGradingResult_Success() throws Exception {
        TeacherReviewRequest request = new TeacherReviewRequest();
        request.setReviewerId(1L);
        request.setComment("批改准确，同意AI评分");
        Map<String, Double> adjustedScores = new HashMap<>();
        adjustedScores.put("Q1", 9.0);
        request.setAdjustedScores(adjustedScores);

        TeacherReviewResponse mockResponse = new TeacherReviewResponse();
        mockResponse.setResultId(testResultId);
        mockResponse.setReviewerId(1L);
        mockResponse.setReviewerComment("批改准确，同意AI评分");
        mockResponse.setAdjustedScores(adjustedScores);
        mockResponse.setRequiresTeacherReview(false);

        when(intelligentGradingService.saveTeacherAdjustment(eq(testResultId), any(TeacherReviewRequest.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(put("/api/ai-score/result/{resultId}/review", testResultId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultId").value(testResultId))
                .andExpect(jsonPath("$.reviewerId").value(1L))
                .andExpect(jsonPath("$.requiresTeacherReview").value(false));

        verify(intelligentGradingService, times(1))
                .saveTeacherAdjustment(eq(testResultId), any(TeacherReviewRequest.class));
    }

    @Test
    @DisplayName("测试3: 教师复核/二次批改 - 结果不存在")
    void testReviewGradingResult_ResultNotFound() throws Exception {
        TeacherReviewRequest request = new TeacherReviewRequest();
        request.setReviewerId(1L);

        when(intelligentGradingService.saveTeacherAdjustment(anyLong(), any(TeacherReviewRequest.class)))
                .thenThrow(new IllegalArgumentException("AI评分记录不存在"));

        mockMvc.perform(put("/api/ai-score/result/{resultId}/review", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("AI评分记录不存在"));
    }

    // ========== 测试4: 查询提交AI评分 ==========
    @Test
    @DisplayName("测试4: 查询提交AI评分 - 成功（不含复核记录）")
    void testGetSubmissionResult_Success_WithoutReviews() throws Exception {
        SubmissionAiResultResponse mockResponse = createSubmissionResultResponse();

        when(intelligentGradingService.getGradingResult(eq(testSubmissionId), eq(false), eq(false)))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/api/ai-score/submission/{submissionId}", testSubmissionId)
                        .param("includeReviews", "false")
                        .param("includeRaw", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submissionId").value(testSubmissionId))
                .andExpect(jsonPath("$.totalScore").value(85.0))
                .andExpect(jsonPath("$.objectiveScores.SINGLE_CHOICE").value(30.0))
                .andExpect(jsonPath("$.subjectiveScores.Q1").value(18.5))
                .andExpect(jsonPath("$.requiresTeacherReview").value(false));

        verify(intelligentGradingService, times(1))
                .getGradingResult(eq(testSubmissionId), eq(false), eq(false));
    }

    @Test
    @DisplayName("测试4: 查询提交AI评分 - 成功（包含复核记录）")
    void testGetSubmissionResult_Success_WithReviews() throws Exception {
        SubmissionAiResultResponse mockResponse = createSubmissionResultResponse();
        
        List<SubmissionAiResultResponse.SubjectiveReviewItem> reviews = new ArrayList<>();
        SubmissionAiResultResponse.SubjectiveReviewItem review = new SubmissionAiResultResponse.SubjectiveReviewItem();
        review.setReviewerId(1L);
        review.setComment("同意AI评分");
        review.setAdjustedScore(2.0);
        reviews.add(review);
        mockResponse.setSubjectiveReviews(reviews);

        when(intelligentGradingService.getGradingResult(eq(testSubmissionId), eq(true), eq(false)))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/api/ai-score/submission/{submissionId}", testSubmissionId)
                        .param("includeReviews", "true")
                        .param("includeRaw", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submissionId").value(testSubmissionId))
                .andExpect(jsonPath("$.subjectiveReviews").isArray())
                .andExpect(jsonPath("$.subjectiveReviews[0].reviewerId").value(1L));

        verify(intelligentGradingService, times(1))
                .getGradingResult(eq(testSubmissionId), eq(true), eq(false));
    }

    @Test
    @DisplayName("测试4: 查询提交AI评分 - 提交不存在")
    void testGetSubmissionResult_SubmissionNotFound() throws Exception {
        when(intelligentGradingService.getGradingResult(anyLong(), anyBoolean(), anyBoolean()))
                .thenThrow(new IllegalArgumentException("提交记录不存在"));

        mockMvc.perform(get("/api/ai-score/submission/{submissionId}", 999L))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("提交记录不存在"));
    }

    /**
     * 创建测试用的SubmissionAiResultResponse对象
     */
    private SubmissionAiResultResponse createSubmissionResultResponse() {
        SubmissionAiResultResponse mockResponse = new SubmissionAiResultResponse();
        mockResponse.setSubmissionId(testSubmissionId);
        mockResponse.setTotalScore(85.0);
        
        Map<String, Double> objectiveScores = new HashMap<>();
        objectiveScores.put("SINGLE_CHOICE", 30.0);
        objectiveScores.put("MULTI_CHOICE", 20.0);
        mockResponse.setObjectiveScores(objectiveScores);
        
        Map<String, Double> subjectiveScores = new HashMap<>();
        subjectiveScores.put("Q1", 18.5);
        subjectiveScores.put("Q2", 16.5);
        mockResponse.setSubjectiveScores(subjectiveScores);
        
        mockResponse.setAiSummary("整体表现良好，逻辑清晰");
        mockResponse.setRequiresTeacherReview(false);
        return mockResponse;
    }
}

