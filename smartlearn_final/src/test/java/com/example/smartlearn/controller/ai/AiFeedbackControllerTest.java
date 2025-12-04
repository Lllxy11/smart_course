package com.example.smartlearn.controller.ai;

import com.example.smartlearn.dto.request.BatchRecommendRequest;
import com.example.smartlearn.dto.request.GenerateFeedbackRequest;
import com.example.smartlearn.dto.response.BatchRecommendationResponse;
import com.example.smartlearn.dto.response.FeedbackListResponse;
import com.example.smartlearn.dto.response.GenerateFeedbackResponse;
import com.example.smartlearn.service.ai.PersonalizedFeedbackService;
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
 * AI反馈控制器单元测试
 * 测试接口：
 * 5. 生成个性化反馈 - POST /api/ai-feedback/submission/{submissionId}
 * 6. 查看任务反馈列表 - GET /api/ai-feedback/task/{taskId}
 * 7. 批量推荐学习资料 - POST /api/ai-feedback/task/{taskId}/recommendations
 */
@WebMvcTest(controllers = AiFeedbackController.class, 
        excludeAutoConfiguration = {org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class})
@DisplayName("AI反馈控制器测试")
class AiFeedbackControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PersonalizedFeedbackService personalizedFeedbackService;

    private Long testSubmissionId;
    private Long testTaskId;

    @BeforeEach
    void setUp() {
        testSubmissionId = 100L;
        testTaskId = 1L;
    }

    // ========== 测试5: 生成个性化反馈 ==========
    @Test
    @DisplayName("测试5: 生成个性化反馈 - 成功")
    void testGenerateFeedback_Success() throws Exception {
        GenerateFeedbackRequest request = new GenerateFeedbackRequest();
        request.setIncludeResources(true);
        request.setIncludePlan(true);

        GenerateFeedbackResponse mockResponse = new GenerateFeedbackResponse();
        mockResponse.setStudentId(testSubmissionId);
        mockResponse.setFeedbackId(1L);
        mockResponse.setFeedbackText("你的答案整体表现良好，逻辑清晰，但可以加强例证。");
        
        List<GenerateFeedbackResponse.ResourceItem> resources = new ArrayList<>();
        GenerateFeedbackResponse.ResourceItem res1 = new GenerateFeedbackResponse.ResourceItem();
        res1.setResourceId(1L);
        res1.setTitle("资源1");
        res1.setType("video");
        resources.add(res1);
        GenerateFeedbackResponse.ResourceItem res2 = new GenerateFeedbackResponse.ResourceItem();
        res2.setResourceId(2L);
        res2.setTitle("资源2");
        res2.setType("pdf");
        resources.add(res2);
        mockResponse.setRecommendedResources(resources);
        mockResponse.setLearningPlan("建议加强练习，重点关注逻辑推理部分");

        when(personalizedFeedbackService.generateFeedback(eq(testSubmissionId), any(GenerateFeedbackRequest.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/ai-feedback/submission/{submissionId}", testSubmissionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(testSubmissionId))
                .andExpect(jsonPath("$.feedbackText").exists())
                .andExpect(jsonPath("$.recommendedResources").isArray());

        verify(personalizedFeedbackService, times(1))
                .generateFeedback(eq(testSubmissionId), any(GenerateFeedbackRequest.class));
    }

    @Test
    @DisplayName("测试5: 生成个性化反馈 - 提交不存在")
    void testGenerateFeedback_SubmissionNotFound() throws Exception {
        GenerateFeedbackRequest request = new GenerateFeedbackRequest();

        when(personalizedFeedbackService.generateFeedback(anyLong(), any(GenerateFeedbackRequest.class)))
                .thenThrow(new IllegalArgumentException("提交记录不存在"));

        mockMvc.perform(post("/api/ai-feedback/submission/{submissionId}", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("提交记录不存在"));
    }

    @Test
    @DisplayName("测试5: 生成个性化反馈 - 无请求体（使用默认值）")
    void testGenerateFeedback_NoRequestBody() throws Exception {
        GenerateFeedbackResponse mockResponse = new GenerateFeedbackResponse();
        mockResponse.setStudentId(testSubmissionId);
        mockResponse.setFeedbackId(1L);
        mockResponse.setFeedbackText("反馈内容");

        when(personalizedFeedbackService.generateFeedback(eq(testSubmissionId), any(GenerateFeedbackRequest.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/ai-feedback/submission/{submissionId}", testSubmissionId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(testSubmissionId));
    }

    // ========== 测试6: 查看任务反馈列表 ==========
    @Test
    @DisplayName("测试6: 查看任务反馈列表 - 成功（默认分页）")
    void testListFeedbackByTask_Success_DefaultPagination() throws Exception {
        FeedbackListResponse mockResponse = new FeedbackListResponse();
        mockResponse.setTaskId(testTaskId);
        mockResponse.setTotal(10);
        mockResponse.setPage(1);
        mockResponse.setSize(20);
        mockResponse.setFeedbackList(new ArrayList<>());

        when(personalizedFeedbackService.listFeedbackByTask(eq(testTaskId), eq(1), eq(20), isNull(), isNull()))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/api/ai-feedback/task/{taskId}", testTaskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(testTaskId))
                .andExpect(jsonPath("$.total").value(10))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(20));

        verify(personalizedFeedbackService, times(1))
                .listFeedbackByTask(eq(testTaskId), eq(1), eq(20), isNull(), isNull());
    }

    @Test
    @DisplayName("测试6: 查看任务反馈列表 - 成功（自定义分页和筛选）")
    void testListFeedbackByTask_Success_WithFilters() throws Exception {
        Long studentId = 1L;
        String status = "completed";

        FeedbackListResponse mockResponse = new FeedbackListResponse();
        mockResponse.setTaskId(testTaskId);
        mockResponse.setTotal(5);
        mockResponse.setPage(2);
        mockResponse.setSize(10);

        when(personalizedFeedbackService.listFeedbackByTask(eq(testTaskId), eq(2), eq(10), eq(studentId), eq(status)))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/api/ai-feedback/task/{taskId}", testTaskId)
                        .param("page", "2")
                        .param("size", "10")
                        .param("studentId", studentId.toString())
                        .param("status", status))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(testTaskId))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(10));

        verify(personalizedFeedbackService, times(1))
                .listFeedbackByTask(eq(testTaskId), eq(2), eq(10), eq(studentId), eq(status));
    }

    @Test
    @DisplayName("测试6: 查看任务反馈列表 - 任务不存在")
    void testListFeedbackByTask_TaskNotFound() throws Exception {
        when(personalizedFeedbackService.listFeedbackByTask(anyLong(), anyInt(), anyInt(), any(), any()))
                .thenThrow(new IllegalArgumentException("任务不存在"));

        mockMvc.perform(get("/api/ai-feedback/task/{taskId}", 999L))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("任务不存在"));
    }

    // ========== 测试7: 批量推荐学习资料 ==========
    @Test
    @DisplayName("测试7: 批量推荐学习资料 - 成功（指定学生）")
    void testBatchRecommend_Success_WithStudents() throws Exception {
        BatchRecommendRequest request = new BatchRecommendRequest();
        request.setStudentIds(Arrays.asList(1L, 2L, 3L));
        request.setTopN(5);
        request.setResourceTypes(Arrays.asList("video", "pdf"));

        BatchRecommendationResponse mockResponse = new BatchRecommendationResponse();
        mockResponse.setTaskId(testTaskId);
        
        List<BatchRecommendationResponse.StudentRecommendation> recommendations = new ArrayList<>();
        BatchRecommendationResponse.StudentRecommendation rec1 = new BatchRecommendationResponse.StudentRecommendation();
        rec1.setStudentId(1L);
        
        List<BatchRecommendationResponse.ResourceSummary> resources = new ArrayList<>();
        BatchRecommendationResponse.ResourceSummary res1 = new BatchRecommendationResponse.ResourceSummary();
        res1.setResourceId(1L);
        res1.setTitle("资源1");
        res1.setType("video");
        resources.add(res1);
        BatchRecommendationResponse.ResourceSummary res2 = new BatchRecommendationResponse.ResourceSummary();
        res2.setResourceId(2L);
        res2.setTitle("资源2");
        res2.setType("pdf");
        resources.add(res2);
        rec1.setResources(resources);
        recommendations.add(rec1);
        mockResponse.setRecommendations(recommendations);

        when(personalizedFeedbackService.recommendResources(eq(testTaskId), any(BatchRecommendRequest.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/ai-feedback/task/{taskId}/recommendations", testTaskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(testTaskId))
                .andExpect(jsonPath("$.recommendations").isArray())
                .andExpect(jsonPath("$.recommendations[0].studentId").value(1L));

        verify(personalizedFeedbackService, times(1))
                .recommendResources(eq(testTaskId), any(BatchRecommendRequest.class));
    }

    @Test
    @DisplayName("测试7: 批量推荐学习资料 - 成功（全部学生）")
    void testBatchRecommend_Success_AllStudents() throws Exception {
        BatchRecommendRequest request = new BatchRecommendRequest();
        // 不指定studentIds，表示全部学生

        BatchRecommendationResponse mockResponse = new BatchRecommendationResponse();
        mockResponse.setTaskId(testTaskId);
        mockResponse.setRecommendations(new ArrayList<>());

        when(personalizedFeedbackService.recommendResources(eq(testTaskId), any(BatchRecommendRequest.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/ai-feedback/task/{taskId}/recommendations", testTaskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(testTaskId));

        verify(personalizedFeedbackService, times(1))
                .recommendResources(eq(testTaskId), any(BatchRecommendRequest.class));
    }

    @Test
    @DisplayName("测试7: 批量推荐学习资料 - 无请求体（使用默认值）")
    void testBatchRecommend_NoRequestBody() throws Exception {
        BatchRecommendRequest defaultRequest = new BatchRecommendRequest();
        BatchRecommendationResponse mockResponse = new BatchRecommendationResponse();
        mockResponse.setTaskId(testTaskId);
        mockResponse.setRecommendations(new ArrayList<>());

        when(personalizedFeedbackService.recommendResources(eq(testTaskId), any(BatchRecommendRequest.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/ai-feedback/task/{taskId}/recommendations", testTaskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(testTaskId));

        verify(personalizedFeedbackService, times(1))
                .recommendResources(eq(testTaskId), any(BatchRecommendRequest.class));
    }

    @Test
    @DisplayName("测试7: 批量推荐学习资料 - 任务不存在")
    void testBatchRecommend_TaskNotFound() throws Exception {
        BatchRecommendRequest request = new BatchRecommendRequest();

        when(personalizedFeedbackService.recommendResources(anyLong(), any(BatchRecommendRequest.class)))
                .thenThrow(new IllegalArgumentException("任务不存在"));

        mockMvc.perform(post("/api/ai-feedback/task/{taskId}/recommendations", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("任务不存在"));
    }
}

