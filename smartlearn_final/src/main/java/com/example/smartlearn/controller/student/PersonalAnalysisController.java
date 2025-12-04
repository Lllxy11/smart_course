package com.example.smartlearn.controller.student;

import com.example.smartlearn.dto.response.ExtendedKnowledgePointRadarResponse;
import com.example.smartlearn.dto.response.PersonalAnalysisResponse;
import com.example.smartlearn.service.student.PersonalAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/student/analysis")
public class PersonalAnalysisController {

    @Autowired
    private PersonalAnalysisService personalAnalysisService;

    /**
     * 获取学生个人分析数据
     * @param studentId 学生ID
     * @return 个人分析数据
     */
    @GetMapping("/personal")
    public ResponseEntity<PersonalAnalysisResponse> getPersonalAnalysis(
            @RequestParam Long studentId) {
        try {
            PersonalAnalysisResponse response = personalAnalysisService.getPersonalAnalysis(studentId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 导出学生个人学情报告
     * @param studentId 学生ID
     * @param format 导出格式 (excel, word, pdf)
     * @return 导出的文件
     */
    @GetMapping("/personal/{studentId}/export")
    public ResponseEntity<String> exportPersonalAnalysis(
            @PathVariable Long studentId,
            @RequestParam(defaultValue = "excel") String format) {
        try {
            // 返回导出链接
            String exportUrl = String.format("/api/reports/personal-analysis/%d/export?format=%s", studentId, format);
            return ResponseEntity.ok(exportUrl);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取学生知识点雷达图数据
     * @param studentId 学生ID
     * @return 知识点雷达图数据
     */
    @GetMapping("/knowledge-point-radar/all-courses")
    public ResponseEntity<ExtendedKnowledgePointRadarResponse> getKnowledgePointRadarData(
            @RequestParam Long studentId) {
        try {
            ExtendedKnowledgePointRadarResponse response = personalAnalysisService.getKnowledgePointRadarData(studentId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
}