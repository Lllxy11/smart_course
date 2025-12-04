package com.example.smartlearn.service.behavior;

import com.example.smartlearn.dto.AnalysisResultDTO;
import com.example.smartlearn.dto.CompletionDTO;
import com.example.smartlearn.dto.HeatmapResponseDTO;
import com.example.smartlearn.model.BehaviorAnalysisReport;
import com.example.smartlearn.model.ClassResource;
import com.example.smartlearn.model.StudentCourse;
import com.example.smartlearn.model.VideoResourceAnalytics;
import com.example.smartlearn.repository.AnalysisStudentCourseRepository;
import com.example.smartlearn.repository.AnalysisVideoRepository;
import com.example.smartlearn.repository.BehaviorAnalysisReportRepository;
import com.example.smartlearn.repository.ClassResourceRepository;
import com.example.smartlearn.repository.VideoEventRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value; // 🟢 引入 Value
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.smartlearn.service.dify.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class BehaviorAnalysisService {

    // 🟢 在这里持有具体的“电话卡” (API Key)
    @Value("${dify.behavior.api-key:}")
    private String behaviorApiKey = "";

    private final AnalysisVideoRepository analysisVideoRepository;
    private final AnalysisStudentCourseRepository analysisStudentCourseRepository;
    private final BehaviorAnalysisReportRepository behaviorAnalysisReportRepository;
    private final VideoEventRepository videoEventRepository;
    private final ClassResourceRepository classResourceRepository;
    private final DifyAiClient difyAiClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public BehaviorAnalysisService(AnalysisVideoRepository analysisVideoRepository,
                                   AnalysisStudentCourseRepository analysisStudentCourseRepository,
                                   BehaviorAnalysisReportRepository behaviorAnalysisReportRepository,
                                   VideoEventRepository videoEventRepository,
                                   ClassResourceRepository classResourceRepository,
                                   DifyAiClient difyAiClient) {
        this.analysisVideoRepository = analysisVideoRepository;
        this.analysisStudentCourseRepository = analysisStudentCourseRepository;
        this.behaviorAnalysisReportRepository = behaviorAnalysisReportRepository;
        this.videoEventRepository = videoEventRepository;
        this.classResourceRepository = classResourceRepository;
        this.difyAiClient = difyAiClient;
    }


    /**
     * 【接口 1 实现】获取课程视频学习热力图与回放点统计
     * 对应 URL: /api/analysis/video/heatmap/{courseId}
     */
    public HeatmapResponseDTO getVideoHeatmap(Long courseId) {
        if (courseId == null) {
            throw new IllegalArgumentException("courseId 不能为空");
        }

        // 1. 基于课程下的全部视频资源建立基准集合，避免遗漏“无人观看”的视频
        Integer courseIdInt = Math.toIntExact(courseId);
        List<ClassResource> courseVideos = classResourceRepository
                .findByCourseIdAndType(courseIdInt, ClassResource.ResourceType.video);

        Map<Long, String> videoResources = new LinkedHashMap<>();
        for (ClassResource resource : courseVideos) {
            if (resource != null && resource.getResourceId() != null) {
                videoResources.put(resource.getResourceId(), resource.getName());
            }
        }

        // 2. 兼容旧数据：如果分析表里还有额外的视频，也一并补齐
        List<VideoResourceAnalytics> allAnalytics = analysisVideoRepository.findAllByCourseId(courseId);
        allAnalytics.stream()
                .map(VideoResourceAnalytics::getResource)
                .filter(Objects::nonNull)
                .forEach(resource -> videoResources.putIfAbsent(resource.getResourceId(), resource.getName()));

        // 3. 按照汇总后的资源列表生成热力图数据
        List<HeatmapResponseDTO.VideoHeatmapDTO> videoHeatmapList = new ArrayList<>();
        for (Map.Entry<Long, String> entry : videoResources.entrySet()) {
            Long videoId = entry.getKey();
            String videoName = entry.getValue();
            List<Object[]> hotSpotsData = videoEventRepository.findHotSpotsByResource(videoId);
            List<HeatmapResponseDTO.HeatmapPointDTO> points = new ArrayList<>();

            // 关键诊断：打印查询到的热点数据条数
            // 这样可以确定 SQL 是否真的返回了数据
            System.out.println("DEBUG - Video ID: " + videoId + ", 找到热点数据条数: " + (hotSpotsData != null ? hotSpotsData.size() : 0));

            if (hotSpotsData != null) {
                for (Object[] row : hotSpotsData) {
                    if (row == null || row.length < 2 || row[0] == null || row[1] == null) {
                        continue;
                    }

                    try {
                        // *** 优化点：添加 Try-Catch 捕获类型转换错误 ***

                        // 1. 更安全的类型转换：统一转为 Number
                        Number startTimeNum = (Number) row[0];
                        Number countNum = (Number) row[1];

                        // 2. 转换成所需的原始类型
                        int startTime = startTimeNum.intValue();
                        long count = countNum.longValue();

                        // 3. 诊断日志：打印转换后的数据点
                        System.out.println("DEBUG - 成功转换热点: Start=" + startTime + ", Count=" + count);

                        String timeSegment = formatTimeSegment(startTime, startTime + 5);
                        points.add(new HeatmapResponseDTO.HeatmapPointDTO(timeSegment, count));

                    } catch (ClassCastException e) {
                        // 致命错误捕获，打印实际类型，以便彻底修复
                        System.err.println("FATAL ERROR: 热力图数据类型转换失败! Resource ID: " + videoId);
                        System.err.println("row[0] 实际类型: " + row[0].getClass().getName() + ", row[1] 实际类型: " + row[1].getClass().getName());
                        e.printStackTrace();

                        // 捕获后跳过这个错误数据点，防止整个请求崩溃
                        continue;
                    } catch (Exception e) {
                        System.err.println("FATAL ERROR: 热力图数据处理未知错误! Resource ID: " + videoId + ", Error: " + e.getMessage());
                        e.printStackTrace();
                        continue;
                    }
                }
            }
            videoHeatmapList.add(new HeatmapResponseDTO.VideoHeatmapDTO(videoId, videoName, points));
        }

        // 最终诊断：打印返回的视频热力图列表大小
        System.out.println("DEBUG - 最终返回视频数量: " + videoHeatmapList.size());

        return new HeatmapResponseDTO(courseId, videoHeatmapList);
    }    // 辅助小工具：把秒数转成 "MM:ss" 格式
    private String formatTimeSegment(int startSec, int endSec) {
        return String.format("%02d:%02d-%02d:%02d", startSec / 60, startSec % 60, endSec / 60, endSec % 60);
    }
    /**
     * 【接口 2 实现】获取学生视频完成率统计
     * 对应 URL: /api/analysis/video/completion/{courseId}
     */
    public List<CompletionDTO> getStudentCompletionStats(Long courseId) {
        List<VideoResourceAnalytics> analyticsList = analysisVideoRepository.findAllByCourseId(courseId);
        Map<Long, List<VideoResourceAnalytics>> studentGroup = analyticsList.stream()
                .filter(a -> a.getStudent() != null)
                .collect(Collectors.groupingBy(a -> a.getStudent().getStudentId()));

        List<CompletionDTO> result = new ArrayList<>();
        for (Map.Entry<Long, List<VideoResourceAnalytics>> entry : studentGroup.entrySet()) {
            List<VideoResourceAnalytics> records = entry.getValue();
            String studentName = records.get(0).getStudent().getStudentName();
            double avgCompletion = records.stream()
                    .mapToDouble(r -> r.getCompletionRate() != null ? r.getCompletionRate() : 0)
                    .average().orElse(0.0);
            double avgTime = records.stream()
                    .mapToDouble(r -> r.getAverageWatchTime() != null ? r.getAverageWatchTime() : 0)
                    .average().orElse(0.0);
            result.add(new CompletionDTO(entry.getKey(), studentName, avgCompletion, avgTime));
        }
        return result;
    }

    /**
     * 【接口 3 实现】分析学习行为与成绩关联 (触发 AI 分析)
     * 对应 URL: /api/analysis/behavior/correlation
     */
    @Transactional
    public AnalysisResultDTO analyzeBehaviorCorrelation(Long courseId) {
        // 1. 获取行为数据
        List<CompletionDTO> behaviorData = getStudentCompletionStats(courseId);

        System.out.println("DEBUG 1 - 行为数据条数: " + (behaviorData != null ? behaviorData.size() : "null")); // 📍 检查点 1

        if (behaviorData == null || behaviorData.isEmpty()) {
            // 如果这里直接抛出异常，就不会有堆栈，直接返回 500
            throw new RuntimeException("没有行为数据，无法分析");
        }
// 2. 获取成绩数据
        List<StudentCourse> courseRecords = Optional.ofNullable(
                analysisStudentCourseRepository.findAllByCourseId(courseId)
        ).orElse(Collections.emptyList());
        System.out.println("DEBUG 2 - 成绩记录条数: " + courseRecords.size()); // 📍 检查点 2

        Map<Long, Double> gradeMap = new HashMap<>();
        for (StudentCourse record : courseRecords) {
            // ⚠️ 危险区：这里很容易报空指针
            if (record.getStudent() != null && record.getFinalGrade() != null) {
                try {
                    Double score = Double.parseDouble(record.getFinalGrade());
                    gradeMap.put(record.getStudent().getStudentId(), score);
                } catch (Exception e) {
                    // 忽略转换错误
                }
            }
        }System.out.println("DEBUG 3 - 有效成绩人数: " + gradeMap.size()); // 📍 检查点 3

        // 3. 拼装给 AI 的数据
        List<Map<String, Object>> aiInput = new ArrayList<>();
        for (CompletionDTO dto : behaviorData) {
            if (gradeMap.containsKey(dto.getStudentId())) {
                Map<String, Object> item = new HashMap<>();
                item.put("student", dto.getStudentName());
                item.put("completion", String.format("%.2f", dto.getCompletionRate()));
                item.put("grade", gradeMap.get(dto.getStudentId()));
                aiInput.add(item);
            }
        }
        System.out.println("DEBUG 4 - 最终送入 AI 的数据条数: " + aiInput.size()); // 📍 检查点 4
        if (aiInput.isEmpty()) {
            throw new RuntimeException("未找到同时拥有【视频记录】和【有效成绩】的学生数据，AI 无法进行分析。");
        }

        // 4. 调用 AI
        String summary = "";
        String comment = "";
        String chartData = "[]";
        Double correlation = 0.0;
        System.out.println("DEBUG 5 - 尝试进行ai分析1" );
        try {
            System.out.println("DEBUG 5 - 尝试进行ai分析2" );
            String dataJson = objectMapper.writeValueAsString(aiInput);
            // 这里 Prompt 保持不变，只是为了生成 JSON 字符串
            String prompt = String.format("""
                    请扮演数据分析师。分析以下课程数据的“视频完成率”与“成绩”的关系。数据我会给你。
                    数据JSON：%s
                                    
                    请严格返回纯 JSON 格式，不要包含 Markdown 代码块标记，必须包含以下字段：
                    - "summaryReport": 结论性的一句话。
                    - "aiComment": 针对教师的详细教学建议。
                    - "correlationValue": 计算出的相关系数（-1.0 到 1.0 之间的数字）。
                    - "chartData": 散点图JSON数组，格式为 [{"x": 完成率数值, "y": 成绩数值}]。
                                        """, dataJson);
            // 实际发送给 Dify 时，这个字符串会作为 inputs.student_data 发送
            String studentDataStr = prompt;
            System.out.println("DEBUG 5 -  studentDataStr ："+studentDataStr );
            // 🟢 调用 Dify 时传入 prompt 和具体的 apiKey
            String resolvedApiKey = (behaviorApiKey == null) ? "" : behaviorApiKey;
            System.out.println("DEBUG 6 -  apikey："+resolvedApiKey );
            String aiResponse = difyAiClient.callDify(studentDataStr, resolvedApiKey);
            System.out.println("DEBUG 7 -  aiResponse："+aiResponse );
            // 🧩 尝试按JSON结构化输出解析
            try {
                JsonNode root = objectMapper.readTree(aiResponse);
                JsonNode resultNode = root.path("aiResponse").isMissingNode()
                        ? root // 兼容直接返回 JSON 的情况
                        : objectMapper.readTree(root.path("aiResponse").asText());
                summary = resultNode.path("summaryReport").asText("");
                comment = resultNode.path("aiComment").asText("");
                correlation = resultNode.path("correlationValue").asDouble(0.0);
                chartData = objectMapper.writeValueAsString(resultNode.path("chartData"));
            } catch (Exception parseEx) {
                // 如果AI没有返回JSON格式，退回到旧逻辑
                System.err.println("AI未按JSON返回，尝试兼容旧格式：" + parseEx.getMessage());
                summary = aiResponse;
            }

        } catch (Exception e) {
            e.printStackTrace();
            summary = "AI 分析服务响应异常: " + e.getMessage();
        }

        // 5. 保存报告
        BehaviorAnalysisReport report = new BehaviorAnalysisReport();
        report.setCourseId(courseId);
        report.setReport(summary + "|||" + comment + "|||" + correlation);
        report.setCharts(chartData);
        report.setCreatedTime(LocalDateTime.now());
        behaviorAnalysisReportRepository.save(report);

        // 6. 组装返回结果
        AnalysisResultDTO result = new AnalysisResultDTO();
        result.setCourseId(courseId);
        result.setSummaryReport(summary);
        result.setAiComment(comment);
        result.setCorrelationValue(correlation);
        result.setChartData(chartData);
        result.setGeneratedAt(LocalDateTime.now());

        return result;
    }

    public AnalysisResultDTO getLatestReport(Long courseId) {
        return behaviorAnalysisReportRepository.findTopByCourseIdOrderByCreatedTimeDesc(courseId)
                .map(r -> {
                    AnalysisResultDTO dto = new AnalysisResultDTO();
                    dto.setCourseId(r.getCourseId());
                    String[] parts = r.getReport().split("\\|\\|\\|");
                    if (parts.length >= 3) {
                        dto.setSummaryReport(parts[0]);
                        dto.setAiComment(parts[1]);
                        try {
                            dto.setCorrelationValue(Double.parseDouble(parts[2]));
                        } catch (NumberFormatException e) {
                            dto.setCorrelationValue(0.0);
                        }
                    } else {
                        dto.setSummaryReport(r.getReport());
                        dto.setAiComment("");
                        dto.setCorrelationValue(0.0);
                    }
                    dto.setChartData(r.getCharts());
                    dto.setGeneratedAt(r.getCreatedTime());
                    return dto;
                })
                .orElse(null);
    }
}