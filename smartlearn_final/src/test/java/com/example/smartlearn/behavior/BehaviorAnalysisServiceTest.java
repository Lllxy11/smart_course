package com.example.smartlearn.behavior;

import com.example.smartlearn.dto.AnalysisResultDTO;
import com.example.smartlearn.dto.CompletionDTO;
import com.example.smartlearn.dto.HeatmapResponseDTO;
import com.example.smartlearn.model.*;
import com.example.smartlearn.repository.AnalysisStudentCourseRepository;
import com.example.smartlearn.repository.*;
import com.example.smartlearn.service.behavior.BehaviorAnalysisService;
import com.example.smartlearn.service.dify.DifyAiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * 奶奶的测试类
 * 覆盖 BehaviorAnalysisService 的各种情况
 */
@ExtendWith(MockitoExtension.class)
class BehaviorAnalysisServiceTest {

    // 1. 模拟所有依赖的组件（假冒的仓库和客户端）
    @Mock
    private AnalysisVideoRepository analysisVideoRepository;
    @Mock
    private AnalysisStudentCourseRepository analysisStudentCourseRepository;
    @Mock
    private BehaviorAnalysisReportRepository behaviorAnalysisReportRepository;
    @Mock
    private VideoEventRepository videoEventRepository;
    @Mock
    private ClassResourceRepository classResourceRepository;
    @Mock
    private DifyAiClient difyAiClient;

    // 2. 注入真正的 Service，把上面那些假冒组件塞进去
    @InjectMocks
    private BehaviorAnalysisService behaviorAnalysisService;

    // 准备一些通用的测试数据
    private final Long COURSE_ID = 1001L;
    private final Long STUDENT_ID = 20001L;

    @BeforeEach
    void setUp() {
        // 每个测试开始前，可以做一些清理工作（这里暂时不需要）
    }

    // ==========================================
    // 第一部分：测试接口 2 (获取视频完成率)
    // ==========================================

    @Test
    @DisplayName("测试：计算完成率 - 正常情况")
    void testGetStudentCompletionStats_Success() {
        // 准备数据：张三看了两个视频，一个完成1.0，一个完成0.5
        List<VideoResourceAnalytics> analytics = new ArrayList<>();
        analytics.add(createAnalytics(STUDENT_ID, "张三", 1.0, 600.0));
        analytics.add(createAnalytics(STUDENT_ID, "张三", 0.5, 300.0));

        // 告诉假仓库：当有人查这个课程时，就返回上面这两条数据
        when(analysisVideoRepository.findAllByCourseId(COURSE_ID)).thenReturn(analytics);

        // 执行
        List<CompletionDTO> result = behaviorAnalysisService.getStudentCompletionStats(COURSE_ID);

        // 验证
        assertNotNull(result);
        assertEquals(1, result.size()); // 应该只有一个学生
        assertEquals("张三", result.get(0).getStudentName());
        assertEquals(0.75, result.get(0).getCompletionRate()); // (1.0 + 0.5) / 2 = 0.75
        assertEquals(450.0, result.get(0).getAvgWatchTime());  // (600 + 300) / 2 = 450
    }

    @Test
    @DisplayName("测试：计算完成率 - 数据中有空指针（容错测试）")
    void testGetStudentCompletionStats_WithNullValues() {
        // 准备数据：包含一条 completionRate 为 null 的脏数据
        VideoResourceAnalytics dirtyData = createAnalytics(STUDENT_ID, "张三", null, null);
        when(analysisVideoRepository.findAllByCourseId(COURSE_ID)).thenReturn(List.of(dirtyData));

        // 执行
        List<CompletionDTO> result = behaviorAnalysisService.getStudentCompletionStats(COURSE_ID);

        // 验证：代码应该把 null 当作 0.0 处理，而不是报错
        assertEquals(0.0, result.get(0).getCompletionRate());
        assertEquals(0.0, result.get(0).getAvgWatchTime());
    }

    @Test
    @DisplayName("测试：课程视频热力图 - 即使没有分析记录也能返回全部视频数量")
    void testGetVideoHeatmap_ReturnsAllCourseVideos() {
        // 课程下有 2 个视频资源
        ClassResource video1 = new ClassResource();
        video1.setResourceId(10L);
        video1.setName("第1节");
        ClassResource video2 = new ClassResource();
        video2.setResourceId(11L);
        video2.setName("第2节");
        when(classResourceRepository.findByCourseIdAndType(COURSE_ID.intValue(), ClassResource.ResourceType.video))
                .thenReturn(List.of(video1, video2));

        // 模拟还没有分析记录
        when(analysisVideoRepository.findAllByCourseId(COURSE_ID)).thenReturn(Collections.emptyList());
        when(videoEventRepository.findHotSpotsByResource(anyLong())).thenReturn(Collections.emptyList());

        HeatmapResponseDTO heatmap = behaviorAnalysisService.getVideoHeatmap(COURSE_ID);

        assertEquals(COURSE_ID, heatmap.getCourseId());
        assertEquals(2, heatmap.getVideos().size(), "应该返回课程下全部的视频数量");
        assertEquals("第1节", heatmap.getVideos().get(0).getVideoName());
        assertEquals("第2节", heatmap.getVideos().get(1).getVideoName());
    }

    // ==========================================
    // 第二部分：测试接口 3 (AI 关联分析) - 核心逻辑
    // ==========================================

    @Test
    @DisplayName("测试：AI分析 - 一切顺利（Happy Path）")
    void testAnalyzeBehaviorCorrelation_Success() {
        // 1. 模拟视频数据
        when(analysisVideoRepository.findAllByCourseId(COURSE_ID))
                .thenReturn(List.of(createAnalytics(STUDENT_ID, "张三", 0.8, 500.0)));

        // 2. 模拟成绩数据
        StudentCourse sc = new StudentCourse();
        Student s = new Student();
        s.setStudentId(STUDENT_ID);
        sc.setStudent(s);
        sc.setFinalGrade("85.5"); // 成绩是字符串
        when(analysisStudentCourseRepository.findAllByCourseId(COURSE_ID))
                .thenReturn(List.of(sc));

        // 3. 模拟 AI 返回正常的 JSON
        String mockAiResponse = """
                {
                    "summaryReport": "正相关",
                    "aiComment": "建议加强练习",
                    "correlationValue": 0.75,
                    "chartData": [{"x":0.8, "y":85.5}]
                }
                """;
        when(difyAiClient.callDify(anyString(),anyString())).thenReturn(mockAiResponse);

        // 执行
        AnalysisResultDTO result = behaviorAnalysisService.analyzeBehaviorCorrelation(COURSE_ID);

        // 验证结果
        assertEquals("正相关", result.getSummaryReport());
        assertEquals(0.75, result.getCorrelationValue());

        // 验证是否保存到了数据库
        verify(behaviorAnalysisReportRepository, times(1)).save(any(BehaviorAnalysisReport.class));
    }

    @Test
    @DisplayName("测试：AI分析 - 只有视频没成绩（抛出异常）")
    void testAnalyze_NoGrades_ShouldThrowException() {
        // 有视频数据
        when(analysisVideoRepository.findAllByCourseId(COURSE_ID))
                .thenReturn(List.of(createAnalytics(STUDENT_ID, "张三", 0.8, 500.0)));

        // 但是没成绩数据（空列表）
        when(analysisStudentCourseRepository.findAllByCourseId(COURSE_ID))
                .thenReturn(Collections.emptyList());

        // 验证：应该抛出 RuntimeException，提示找不到匹配数据
        Exception exception = assertThrows(RuntimeException.class, () -> {
            behaviorAnalysisService.analyzeBehaviorCorrelation(COURSE_ID);
        });
        assertTrue(exception.getMessage().contains("未找到同时拥有"));
    }

    @Test
    @DisplayName("测试：AI分析 - 成绩是“缺考”等非数字字符（自动忽略）")
    void testAnalyze_InvalidGradeFormat_ShouldSkip() {
        // 视频数据
        when(analysisVideoRepository.findAllByCourseId(COURSE_ID))
                .thenReturn(List.of(createAnalytics(STUDENT_ID, "张三", 0.8, 500.0)));

        // 成绩数据是 "缺考"
        StudentCourse sc = new StudentCourse();
        Student s = new Student();
        s.setStudentId(STUDENT_ID);
        sc.setStudent(s);
        sc.setFinalGrade("缺考"); // 无法转为 Double
        when(analysisStudentCourseRepository.findAllByCourseId(COURSE_ID))
                .thenReturn(List.of(sc));

        // 因为唯一的学生成绩无效，最终匹配列表为空，应该报错
        assertThrows(RuntimeException.class, () -> {
            behaviorAnalysisService.analyzeBehaviorCorrelation(COURSE_ID);
        });
    }

    @Test
    @DisplayName("测试：AI分析 - AI 服务挂了或返回乱码（容错处理）")
    void testAnalyze_AiFailure_ShouldHandleGracefully() {
        // 1. 准备正常的基础数据
        when(analysisVideoRepository.findAllByCourseId(COURSE_ID))
                .thenReturn(List.of(createAnalytics(STUDENT_ID, "张三", 0.8, 500.0)));
        StudentCourse sc = new StudentCourse();
        Student s = new Student();
        s.setStudentId(STUDENT_ID);
        sc.setStudent(s);
        sc.setFinalGrade("90");
        when(analysisStudentCourseRepository.findAllByCourseId(COURSE_ID))
                .thenReturn(List.of(sc));

        // 2. 模拟 AI 抛出异常（比如网络超时）
        when(difyAiClient.callDify(anyString(),anyString())).thenThrow(new RuntimeException("Dify timeout"));

        // 执行
        AnalysisResultDTO result = behaviorAnalysisService.analyzeBehaviorCorrelation(COURSE_ID);

        // 验证：程序不应该崩溃，而是返回默认错误信息
        assertTrue(result.getSummaryReport().contains("异常"));
        assertEquals("[]", result.getChartData());

        // 即使 AI 失败，也应该保存一份包含错误信息的报告
        verify(behaviorAnalysisReportRepository, times(1)).save(any(BehaviorAnalysisReport.class));
    }

    // ==========================================
    // 第三部分：测试接口 4 (获取最新报告)
    // ==========================================

    @Test
    @DisplayName("测试：获取报告 - 正常解析分隔符")
    void testGetLatestReport_Success() {
        BehaviorAnalysisReport report = new BehaviorAnalysisReport();
        report.setCourseId(COURSE_ID);
        report.setCreatedTime(LocalDateTime.now());
        // 模拟存储格式：summary|||comment|||correlation
        report.setReport("结论很好|||建议保持|||0.88");
        report.setCharts("{}");

        when(behaviorAnalysisReportRepository.findTopByCourseIdOrderByCreatedTimeDesc(COURSE_ID))
                .thenReturn(Optional.of(report));

        AnalysisResultDTO dto = behaviorAnalysisService.getLatestReport(COURSE_ID);

        assertEquals("结论很好", dto.getSummaryReport());
        assertEquals("建议保持", dto.getAiComment());
        assertEquals(0.88, dto.getCorrelationValue());
    }

    @Test
    @DisplayName("测试：获取报告 - 老版本数据（没有分隔符）")
    void testGetLatestReport_LegacyFormat() {
        BehaviorAnalysisReport report = new BehaviorAnalysisReport();
        report.setReport("这是一段纯文本的老报告"); // 没有 |||

        when(behaviorAnalysisReportRepository.findTopByCourseIdOrderByCreatedTimeDesc(COURSE_ID))
                .thenReturn(Optional.of(report));

        AnalysisResultDTO dto = behaviorAnalysisService.getLatestReport(COURSE_ID);

        assertEquals("这是一段纯文本的老报告", dto.getSummaryReport());
        assertEquals("", dto.getAiComment()); // 应该为空
        assertEquals(0.0, dto.getCorrelationValue()); // 默认为0
    }

    // ==========================================
    // 辅助方法：快速造数据
    // ==========================================
    private VideoResourceAnalytics createAnalytics(Long studentId, String name, Double rate, Double time) {
        VideoResourceAnalytics va = new VideoResourceAnalytics();
        Student s = new Student();
        s.setStudentId(studentId);
        s.setStudentName(name);
        va.setStudent(s);
        va.setCompletionRate(rate);
        va.setAverageWatchTime(time);

        // 为了防止空指针，设置一个假资源
        ClassResource r = new ClassResource();
        r.setResourceId(1L);
        va.setResource(r);

        return va;
    }
}