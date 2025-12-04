package com.example.smartlearn.behavior.controller;

import com.example.smartlearn.controller.behavior.BehaviorAnalysisController;
import com.example.smartlearn.dto.AnalysisResultDTO;
import com.example.smartlearn.dto.CompletionDTO;
import com.example.smartlearn.dto.HeatmapResponseDTO;
// 引入 HeatmapResponseDTO 的内部静态类用于构造 Mock 对象
import com.example.smartlearn.dto.HeatmapResponseDTO.HeatmapPointDTO;
import com.example.smartlearn.dto.HeatmapResponseDTO.VideoHeatmapDTO;
import com.example.smartlearn.service.behavior.BehaviorAnalysisService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
// 导入 Spring Security MockMvc 的 CSRF 后处理器，用于修复 POST 请求 403 错误
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 行为分析模块 Controller 测试
 * 涵盖 /api/analysis 下所有接口
 */
@WebMvcTest(BehaviorAnalysisController.class)
// 统一设置 Mock 用户，具有 TEACHER 和 ADMIN 角色，解决 401/403
@WithMockUser(username = "teacher", roles = {"TEACHER", "ADMIN"})
public class BehaviorAnalysisControllerTest {

    private static final String BASE_URL = "/api/analysis";
    private static final Long COURSE_ID = 100L;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BehaviorAnalysisService behaviorAnalysisService;

    // 用于序列化请求体
    private final ObjectMapper objectMapper = new ObjectMapper();

    // =================================================================================
    // 接口 1: GET /api/analysis/video/heatmap/{courseId}
    // =================================================================================

    @Test
    @DisplayName("测试：GET /video/heatmap - 成功返回热力图数据 (预期 200)")
    void testGetCourseVideoHeatmap_Success() throws Exception {
        // 1. 构造 HeatmapPointDTO
        HeatmapPointDTO point1 = new HeatmapPointDTO("00:00-00:05", 10L);
        HeatmapPointDTO point2 = new HeatmapPointDTO("00:05-00:10", 5L);

        // 2. 构造 VideoHeatmapDTO
        VideoHeatmapDTO videoData = new VideoHeatmapDTO(
                200L,
                "第一课 绪论",
                List.of(point1, point2)
        );

        // 3. 构造 HeatmapResponseDTO
        HeatmapResponseDTO mockHeatmap = new HeatmapResponseDTO(COURSE_ID, List.of(videoData));

        when(behaviorAnalysisService.getVideoHeatmap(COURSE_ID)).thenReturn(mockHeatmap);

        mockMvc.perform(get(BASE_URL + "/video/heatmap/{courseId}", COURSE_ID))
                .andExpect(status().isOk()) // 预期 200
                .andExpect(content().contentType(MediaType.APPLICATION_JSON)) // ✅ 修正：使用不带 charset 的 MediaType
                .andExpect(jsonPath("$.courseId").value(COURSE_ID))
                // 修正：检查 videos 数组
                .andExpect(jsonPath("$.videos").isArray())
                .andExpect(jsonPath("$.videos").isNotEmpty())
                .andExpect(jsonPath("$.videos[0].videoId").value(200L))
                .andExpect(jsonPath("$.videos[0].videoName").value("第一课 绪论"))
                // 检查嵌套的 heatmap 数组
                .andExpect(jsonPath("$.videos[0].heatmap").isArray())
                .andExpect(jsonPath("$.videos[0].heatmap[0].timeSegment").value("00:00-00:05"))
                .andExpect(jsonPath("$.videos[0].heatmap[0].viewCount").value(10L));

        verify(behaviorAnalysisService, times(1)).getVideoHeatmap(COURSE_ID);
    }

    // =================================================================================
    // 接口 3: POST /api/analysis/behavior/correlation
    // =================================================================================

    @Test
    @DisplayName("测试：POST /correlation - 成功触发分析 (预期 200)")
    void testAnalyzeBehaviorCorrelation_Success() throws Exception {
        // Mock Service 返回值
        AnalysisResultDTO mockResult = new AnalysisResultDTO();
        mockResult.setCourseId(COURSE_ID);
        mockResult.setSummaryReport("分析成功");
        when(behaviorAnalysisService.analyzeBehaviorCorrelation(COURSE_ID)).thenReturn(mockResult);

        Map<String, Object> requestBody = Map.of("courseId", COURSE_ID);
        String jsonRequest = objectMapper.writeValueAsString(requestBody);

        mockMvc.perform(post(BASE_URL + "/behavior/correlation")
                        .contentType(MediaType.APPLICATION_JSON_UTF8) // 请求 Content-Type 保持不变
                        .content(jsonRequest)
                        .with(csrf()))
                .andExpect(status().isOk()) // 预期 200
                .andExpect(content().contentType(MediaType.APPLICATION_JSON)) // ✅ 修正断言：使用不带 charset 的 MediaType
                .andExpect(jsonPath("$.summaryReport").value("分析成功"));

        verify(behaviorAnalysisService, times(1)).analyzeBehaviorCorrelation(COURSE_ID);
    }

    @Test
    @DisplayName("测试：POST /correlation - 缺少 courseId 参数 (预期 400)")
    void testAnalyzeBehaviorCorrelation_MissingParam() throws Exception {
        // Controller 应该因为缺少 courseId 而抛出 IllegalArgumentException，转化为 400
        Map<String, Object> requestBody = Map.of("otherParam", "value");
        String jsonRequest = objectMapper.writeValueAsString(requestBody);

        mockMvc.perform(post(BASE_URL + "/behavior/correlation")
                        .contentType(MediaType.APPLICATION_JSON_UTF8)
                        .content(jsonRequest)
                        .with(csrf()))
                .andExpect(status().isBadRequest()); // 预期 400
    }

    // =================================================================================
    // 接口 4: GET /api/analysis/behavior/report/{courseId}
    // =================================================================================

    @Test
    @DisplayName("测试：GET /behavior/report - 成功返回报告")
    void testGetAiBehaviorReport_Found() throws Exception {
        // Mock Service 返回值
        AnalysisResultDTO mockReport = new AnalysisResultDTO();
        mockReport.setCourseId(COURSE_ID);
        mockReport.setAiComment("建议调整教学节奏");
        mockReport.setChartData("[]"); // 确保有数据
        mockReport.setGeneratedAt(LocalDateTime.now());
        when(behaviorAnalysisService.getLatestReport(COURSE_ID)).thenReturn(mockReport);

        mockMvc.perform(get(BASE_URL + "/behavior/report/{courseId}", COURSE_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON)) // ✅ 统一使用不带 charset 的 MediaType
                .andExpect(jsonPath("$.aiComment").value("建议调整教学节奏"));

        verify(behaviorAnalysisService, times(1)).getLatestReport(COURSE_ID);
    }

    @Test
    @DisplayName("测试：GET /behavior/report - 未找到报告，返回默认空对象")
    void testGetAiBehaviorReport_NotFound() throws Exception {
        // Mock Service 返回 null
        when(behaviorAnalysisService.getLatestReport(COURSE_ID)).thenReturn(null);

        mockMvc.perform(get(BASE_URL + "/behavior/report/{courseId}", COURSE_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON)) // ✅ 统一使用不带 charset 的 MediaType
                .andExpect(jsonPath("$.summaryReport").value("暂无分析报告，请先点击分析按钮。")) // 验证默认值
                .andExpect(jsonPath("$.chartData").value(Matchers.nullValue()));

        verify(behaviorAnalysisService, times(1)).getLatestReport(COURSE_ID);
    }

    // =================================================================================
    // 接口 2: GET /api/analysis/video/completion/{courseId}
    // =================================================================================

    @Test
    @DisplayName("测试：GET /video/completion - 成功返回完成率统计 (预期 200)")
    void testGetStudentVideoCompletion_Success() throws Exception {
        // Mock Service 返回值
        // 修正：使用有参构造函数 (Long studentId, String studentName, Double completionRate, Double avgWatchTime)
        CompletionDTO mockCompletion = new CompletionDTO(1L, "张三", 0.9, 120.5);

        List<CompletionDTO> mockList = Collections.singletonList(mockCompletion);
        when(behaviorAnalysisService.getStudentCompletionStats(COURSE_ID)).thenReturn(mockList);

        mockMvc.perform(get(BASE_URL + "/video/completion/{courseId}", COURSE_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON)) // ✅ 统一使用不带 charset 的 MediaType
                .andExpect(jsonPath("$[0].studentId").value(1L))
                .andExpect(jsonPath("$[0].completionRate").value(0.9));

        verify(behaviorAnalysisService, times(1)).getStudentCompletionStats(COURSE_ID);
    }
}