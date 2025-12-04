package com.example.smartlearn.controller.report;

import com.example.smartlearn.service.report.ReportExportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class ReportExportController {

    @Autowired
    private ReportExportService reportExportService;

    /**
     * 导出个人学情报告
     * @param studentId 学生ID
     * @param format 导出格式 (excel, word, pdf)
     * @return 导出的文件
     */
    @GetMapping("/personal-analysis/{studentId}/export")
    public ResponseEntity<ByteArrayResource> exportPersonalAnalysisReport(
            @PathVariable Long studentId,
            @RequestParam(defaultValue = "excel") String format) {
        try {
            byte[] reportData = reportExportService.exportPersonalAnalysisReport(studentId, format);
            
            String fileName = "personal_analysis_report_" + studentId + "." + getFileExtension(format);
            MediaType mediaType = getMediaType(format);
            
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .contentType(mediaType)
                    .contentLength(reportData.length)
                    .body(new ByteArrayResource(reportData));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 导出班级知识点掌握报告
     * @param courseId 课程ID
     * @param format 导出格式 (excel, word, pdf)
     * @return 导出的文件
     */
    @GetMapping("/knowledge-point/{courseId}/export")
    public ResponseEntity<ByteArrayResource> exportKnowledgePointReport(
            @PathVariable Long courseId,
            @RequestParam(defaultValue = "excel") String format) {
        try {
            byte[] reportData = reportExportService.exportKnowledgePointReport(courseId, format);
            
            String fileName = "knowledge_point_report_" + courseId + "." + getFileExtension(format);
            MediaType mediaType = getMediaType(format);
            
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .contentType(mediaType)
                    .contentLength(reportData.length)
                    .body(new ByteArrayResource(reportData));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 导出教学复盘表
     * @param courseId 课程ID
     * @param format 导出格式 (excel, word, pdf)
     * @return 导出的文件
     */
    @GetMapping("/teaching-review/{courseId}/export")
    public ResponseEntity<ByteArrayResource> exportTeachingReview(
            @PathVariable Long courseId,
            @RequestParam(defaultValue = "excel") String format) {
        try {
            byte[] reportData = reportExportService.exportTeachingReview(courseId, format);
            
            String fileName = "teaching_review_" + courseId + "." + getFileExtension(format);
            MediaType mediaType = getMediaType(format);
            
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .contentType(mediaType)
                    .contentLength(reportData.length)
                    .body(new ByteArrayResource(reportData));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据格式获取文件扩展名
     */
    private String getFileExtension(String format) {
        switch (format.toLowerCase()) {
            case "excel": return "xlsx";
            case "word": return "docx";
            case "pdf": return "pdf";
            default: return "xlsx";
        }
    }

    /**
     * 根据格式获取媒体类型
     */
    private MediaType getMediaType(String format) {
        switch (format.toLowerCase()) {
            case "excel": return new MediaType("application", "vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            case "word": return new MediaType("application", "vnd.openxmlformats-officedocument.wordprocessingml.document");
            case "pdf": return MediaType.APPLICATION_PDF;
            default: return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}