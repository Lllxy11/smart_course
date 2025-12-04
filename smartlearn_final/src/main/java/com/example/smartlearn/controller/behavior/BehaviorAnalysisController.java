package com.example.smartlearn.controller.behavior;
import com.example.smartlearn.dto.AnalysisResultDTO;
import com.example.smartlearn.dto.CompletionDTO;
import com.example.smartlearn.dto.HeatmapResponseDTO;
import com.example.smartlearn.service.behavior.BehaviorAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 行为分析模块接口
 * 对接文档：3.4 学习行为分析模块
 */
@RestController
@RequestMapping("/api/analysis")
public class BehaviorAnalysisController {

    private final BehaviorAnalysisService behaviorAnalysisService;

    @Autowired
    public BehaviorAnalysisController(BehaviorAnalysisService behaviorAnalysisService) {
        this.behaviorAnalysisService = behaviorAnalysisService;
    }
    /**
     * 【接口 1】获取课程视频热力图 (GET)
     * GET /api/analysis/video/heatmap/{courseId}
     */
    @GetMapping("/video/heatmap/{courseId}")
    public HeatmapResponseDTO getCourseVideoHeatmap(@PathVariable Long courseId) {
        return behaviorAnalysisService.getVideoHeatmap(courseId);
    }
    /**
     * 【接口 2】获取学生视频完成率
     * GET /api/analysis/video/completion/{courseId}
     */
    @GetMapping("/video/completion/{courseId}")
    public List<CompletionDTO> getStudentVideoCompletion(@PathVariable Long courseId) {
        return behaviorAnalysisService.getStudentCompletionStats(courseId);
    }

    /**
     * 【接口 3】分析学习行为与成绩关联 (触发 AI 分析)
     * POST /api/analysis/behavior/correlation
     * 请求体: { "courseId": 1001, "useAI": true ... }
     */
    @PostMapping("/behavior/correlation")
    public AnalysisResultDTO analyzeBehaviorCorrelation(@RequestBody Map<String, Object> requestBody) {
        // 从 JSON 请求体中获取 courseId
        // 注意：虽然文档里有 useAI 等参数，但目前核心逻辑只依赖 courseId
        if (!requestBody.containsKey("courseId")) {
            throw new IllegalArgumentException("缺少必填参数: courseId");
        }

        // 将 Object 转为 Long (容错处理)
        Object idObj = requestBody.get("courseId");
        Long courseId = Long.valueOf(idObj.toString());

        return behaviorAnalysisService.analyzeBehaviorCorrelation(courseId);
    }

    /**
     * 【接口 4】获取 AI 行为分析报告 (查询历史结果)
     * GET /api/analysis/behavior/report/{courseId}
     */
    @GetMapping("/behavior/report/{courseId}")
    public AnalysisResultDTO getAiBehaviorReport(@PathVariable Long courseId) {
        AnalysisResultDTO report = behaviorAnalysisService.getLatestReport(courseId);

        if (report == null) {
            // 如果没查到，返回一个空对象或者抛出 404 (根据您的异常处理习惯)
            // 这里为了前端不报错，返回一个空的提示
            AnalysisResultDTO empty = new AnalysisResultDTO();
            empty.setCourseId(courseId);
            empty.setSummaryReport("暂无分析报告，请先点击分析按钮。");
            return empty;
        }
        return report;
    }
}