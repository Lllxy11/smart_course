package com.example.smartlearn.behavior;
import com.example.smartlearn.dto.AnalysisResultDTO;
import com.example.smartlearn.dto.CompletionDTO;
import com.example.smartlearn.dto.HeatmapResponseDTO;
import com.example.smartlearn.model.*;
import com.example.smartlearn.repository.*;
import com.example.smartlearn.service.behavior.BehaviorAnalysisService;
import com.example.smartlearn.service.dify.DifyAiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 奶奶的集成测试 v3.0
 * 重点验证：业务逻辑流转、API Key 的传递、数据聚合准确性
 */
@SpringBootTest(properties = {
        "dify.behavior.api-key=test-behavior-key-123" // 在测试环境中注入一个假的 Key
})
public class BehaviorAnalysisServiceIntegrationTest {

    private final Long COURSE_ID = 1001L;

    @Autowired
    private BehaviorAnalysisService behaviorAnalysisService;

    // ===================================
    // Mock 所有的外部依赖
    // ===================================

    @MockBean
    private AnalysisVideoRepository analysisVideoRepository;
    @MockBean
    private AnalysisStudentCourseRepository analysisStudentCourseRepository;
    @MockBean
    private BehaviorAnalysisReportRepository behaviorAnalysisReportRepository;
    @MockBean
    private VideoEventRepository videoEventRepository;
    @MockBean
    private ClassResourceRepository classResourceRepository;
    @MockBean
    private DifyAiClient difyAiClient; // 我们 Mock 这个“公共电话亭”

    @BeforeEach
    void setUp() {
        // 确保 Key 被正确注入（虽然 @SpringBootTest properties 应该生效，双重保险）
        ReflectionTestUtils.setField(behaviorAnalysisService, "behaviorApiKey", "test-behavior-key-123");
    }

    // ===================================
    // 核心测试：AI 分析流程
    // ===================================

    @Test
    @DisplayName("测试：AI分析 - 验证 API Key 是否正确传递给 Client")
    void testAnalyzeBehaviorCorrelation_ApiKeyPassed() {
        // 1. 准备数据
        when(analysisStudentCourseRepository.findAllByCourseId(COURSE_ID))
                .thenReturn(List.of(createStudentCourse(1L, "90")));
        when(analysisVideoRepository.findAllByCourseId(COURSE_ID))
                .thenReturn(List.of(createAnalytics(1L, 0.9, 300.0)));

        // 2. 模拟 Dify 返回符合格式的结果
        String mockAiResponse = "总结报告|||建议内容|||0.95";
        // 注意：这里模拟的是 Client 已经完成了 JSON 解析，返回了干净的文本
        when(difyAiClient.callDify(anyString(), anyString())).thenReturn(mockAiResponse);

        // 3. 执行
        behaviorAnalysisService.analyzeBehaviorCorrelation(COURSE_ID);

        // 4. 【关键验证】验证 callDify 方法的第二个参数是否是我们配置的 Key
        verify(difyAiClient).callDify(anyString(), eq("test-behavior-key-123"));

        // 验证是否保存了报告
        verify(behaviorAnalysisReportRepository).save(any(BehaviorAnalysisReport.class));
    }

    @Test
    @DisplayName("测试：AI分析 - 数据不足时抛出异常")
    void testAnalyzeBehaviorCorrelation_NoData() {
        // 模拟空数据
        when(analysisVideoRepository.findAllByCourseId(COURSE_ID)).thenReturn(Collections.emptyList());

        assertThrows(RuntimeException.class, () ->
                behaviorAnalysisService.analyzeBehaviorCorrelation(COURSE_ID)
        );

        // 验证不会调用 AI
        verify(difyAiClient, never()).callDify(anyString(), anyString());
    }

    @Test
    @DisplayName("测试：AI分析 - AI 返回格式错误时的容错处理")
    void testAnalyzeBehaviorCorrelation_AiFormatError() {
        // 准备数据...
        when(analysisStudentCourseRepository.findAllByCourseId(COURSE_ID)).thenReturn(List.of(createStudentCourse(1L, "90")));
        when(analysisVideoRepository.findAllByCourseId(COURSE_ID)).thenReturn(List.of(createAnalytics(1L, 0.9, 300.0)));

        // 模拟 AI 返回了不带 ||| 的乱码
        when(difyAiClient.callDify(anyString(), anyString())).thenReturn("这是一段没有分隔符的错误回复");

        // 执行
        AnalysisResultDTO result = behaviorAnalysisService.analyzeBehaviorCorrelation(COURSE_ID);

        // 验证：整个回复应被当作 summary，其他字段设为默认值
        assertEquals("这是一段没有分隔符的错误回复", result.getSummaryReport());
        assertEquals(0.0, result.getCorrelationValue());
    }

    // ===================================
    // 其他辅助方法
    // ===================================

    private StudentCourse createStudentCourse(Long studentId, String grade) {
        Student s = new Student(); s.setStudentId(studentId); s.setStudentName("S"+studentId);
        Course c = new Course(); c.setCourseId(COURSE_ID);
        StudentCourse sc = new StudentCourse(); sc.setStudent(s); sc.setCourse(c); sc.setFinalGrade(grade);
        return sc;
    }
    private VideoResourceAnalytics createAnalytics(Long studentId, Double rate, Double time) {
        VideoResourceAnalytics va = new VideoResourceAnalytics();
        Student s = new Student(); s.setStudentId(studentId); s.setStudentName("S"+studentId);
        va.setStudent(s); va.setCompletionRate(rate); va.setAverageWatchTime(time);
        ClassResource cr = new ClassResource(); cr.setResourceId(1L); va.setResource(cr);
        return va;
    }
}