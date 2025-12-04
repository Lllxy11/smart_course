package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.dto.response.ClassGradeDistributionResponse;
import com.example.smartlearn.dto.response.ClassGradeTrendResponse;
import com.example.smartlearn.dto.response.CourseGradeReportResponse;
import com.example.smartlearn.dto.response.GradeAnalysisResponse;
import com.example.smartlearn.dto.response.KnowledgePointHeatmapResponse;
import com.example.smartlearn.dto.response.StudentProfileResponse;
import com.example.smartlearn.dto.response.TeachingReviewResponse;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.service.teacher.GradeAnalysisService;
import com.example.smartlearn.service.report.ReportExportService;
import com.example.smartlearn.service.teacher.GradeReportExportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 成绩分析控制器
 * 基于现有表结构，无需创建新表
 */
@RestController
@RequestMapping("/api/grade-analysis")
public class GradeAnalysisController {

    private static final Logger logger = LoggerFactory.getLogger(GradeAnalysisController.class);

    @Autowired
    private GradeAnalysisService gradeAnalysisService;

    @Autowired
    private ReportExportService reportExportService;

    @Autowired
    private GradeReportExportService gradeReportExportService;

    @Autowired
    private CourseRepository courseRepository;

    /**
     * 获取学生成绩分析（教师端）
     */
    @GetMapping("/student/{studentId}/course/{courseId}")
    public ResponseEntity<?> getStudentGradeAnalysis(
            @PathVariable Long studentId,
            @PathVariable Long courseId) {
        // 参数验证
        if (studentId == null || studentId <= 0) {
            return ResponseEntity.badRequest().body("无效的学生ID");
        }
        if (courseId == null || courseId <= 0) {
            return ResponseEntity.badRequest().body("无效的课程ID");
        }

        try {
            GradeAnalysisResponse analysis = gradeAnalysisService.getStudentGradeAnalysis(studentId, courseId);
            return ResponseEntity.ok(analysis);
        } catch (Exception e) {
            logger.error("获取学生成绩分析失败: " + e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("获取学生成绩分析失败: " + e.getMessage());
        }
    }

    /**
     * 生成学生核心画像
     */
    @GetMapping("/student/{studentId}/profile")
    public ResponseEntity<?> generateStudentProfile(
            @PathVariable Long studentId) {
        // 参数验证
        if (studentId == null || studentId <= 0) {
            return ResponseEntity.badRequest().body("无效的学生ID");
        }

        try {
            StudentProfileResponse profile = gradeAnalysisService.generateStudentProfile(studentId);
            return ResponseEntity.ok(profile);
        } catch (Exception e) {
            logger.error("生成学生核心画像失败: " + e.getMessage(), e);
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("生成学生核心画像失败: " + e.getMessage());
        }
    }

    /**
     * 生成教学复盘表
     */
    @GetMapping("/course/{courseId}/teaching-review")
    public ResponseEntity<?> generateTeachingReview(
            @PathVariable Long courseId) {
        // 参数验证
        if (courseId == null || courseId <= 0) {
            return ResponseEntity.badRequest().body("无效的课程ID");
        }

        try {
            TeachingReviewResponse review = gradeAnalysisService.generateTeachingReview(courseId);
            return ResponseEntity.ok(review);
        } catch (Exception e) {
            logger.error("生成教学复盘表失败: " + e.getMessage(), e);
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("生成教学复盘表失败: " + e.getMessage());
        }
    }

    /**
     * 导出教学复盘表为Excel
     */
    @GetMapping("/course/{courseId}/teaching-review/export")
    public ResponseEntity<?> exportTeachingReview(@PathVariable Long courseId) {
        // 参数验证
        if (courseId == null || courseId <= 0) {
            return ResponseEntity.badRequest().body("无效的课程ID");
        }

        try {
            byte[] excelData = reportExportService.exportTeachingReview(courseId, "excel");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment",
                    String.format("teaching_review_%d.xlsx", courseId));

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelData);
        } catch (Exception e) {
            logger.error("导出教学复盘表失败: " + e.getMessage(), e);
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("导出教学复盘表失败: " + e.getMessage());
        }
    }

    /**
     * 导出自定义格式的教学复盘表
     */
    @GetMapping("/course/{courseId}/teaching-review/export-custom")
    public ResponseEntity<?> exportCustomTeachingReview(
            @PathVariable Long courseId,
            @RequestParam(defaultValue = "excel") String format) {
        // 参数验证
        if (courseId == null || courseId <= 0) {
            return ResponseEntity.badRequest().body("无效的课程ID");
        }

        try {
            // 执行导出
            byte[] exportData = reportExportService.exportTeachingReview(courseId, format);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);

            String fileExtension = getFileExtension(format);
            headers.setContentDispositionFormData("attachment",
                    String.format("teaching_review_%d.%s", courseId, fileExtension));

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(exportData);
        } catch (Exception e) {
            logger.error("导出自定义格式的教学复盘表失败: " + e.getMessage(), e);
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("导出失败: " + e.getMessage());
        }
    }

    /**
     * 获取课程成绩报表
     */
    @GetMapping("/course/{courseId}/report")
    public ResponseEntity<?> getCourseGradeReport(
            @PathVariable Long courseId) {
        // 参数验证
        if (courseId == null || courseId <= 0) {
            return ResponseEntity.badRequest().body("无效的课程ID");
        }

        try {
            CourseGradeReportResponse report = gradeAnalysisService.getCourseGradeReport(courseId);
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            logger.error("获取课程成绩报表失败: " + e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("获取课程成绩报表失败: " + e.getMessage());
        }
    }

    /**
     * 获取班级成绩分布数据
     */
    @GetMapping("/course/{courseId}/class-distribution")
    public ResponseEntity<?> getClassGradeDistribution(
            @PathVariable Long courseId) {
        // 参数验证
        if (courseId == null || courseId <= 0) {
            return ResponseEntity.badRequest().body("无效的课程ID");
        }

        try {
            ClassGradeDistributionResponse distribution = gradeAnalysisService.getClassGradeDistribution(courseId);
            return ResponseEntity.ok(distribution);
        } catch (Exception e) {
            logger.error("获取班级成绩分布数据失败: " + e.getMessage(), e);
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("获取班级成绩分布数据失败: " + e.getMessage());
        }
    }

    /**
     * 获取班级成绩趋势数据
     */
    @GetMapping("/course/{courseId}/class-trend")
    public ResponseEntity<?> getClassGradeTrend(
            @PathVariable Long courseId) {
        // 参数验证
        if (courseId == null || courseId <= 0) {
            return ResponseEntity.badRequest().body("无效的课程ID");
        }

        try {
            ClassGradeTrendResponse trend = gradeAnalysisService.getClassGradeTrend(courseId);
            return ResponseEntity.ok(trend);
        } catch (Exception e) {
            logger.error("获取班级成绩趋势数据失败: " + e.getMessage(), e);
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("获取班级成绩趋势数据失败: " + e.getMessage());
        }
    }

    /**
     * 获取班级知识点掌握热力图数据
     */
    @GetMapping("/course/{courseId}/knowledge-point-heatmap")
    public ResponseEntity<?> getKnowledgePointHeatmap(
            @PathVariable Long courseId) {
        // 参数验证
        if (courseId == null || courseId <= 0) {
            return ResponseEntity.badRequest().body("无效的课程ID");
        }

        try {
            KnowledgePointHeatmapResponse heatmap = gradeAnalysisService.getClassKnowledgePointMasteryHeatmap(courseId);
            return ResponseEntity.ok(heatmap);
        } catch (Exception e) {
            logger.error("获取班级知识点掌握热力图数据失败: " + e.getMessage(), e);
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("获取班级知识点掌握热力图数据失败: " + e.getMessage());
        }
    }

    /**
     * 导出班级知识点掌握报告
     */
    @GetMapping("/course/{courseId}/knowledge-point-heatmap/export")
    public ResponseEntity<?> exportKnowledgePointHeatmap(
            @PathVariable Long courseId,
            @RequestParam(defaultValue = "excel") String format) {
        // 参数验证
        if (courseId == null || courseId <= 0) {
            return ResponseEntity.badRequest().body("无效的课程ID");
        }

        try {
            byte[] exportData = reportExportService.exportKnowledgePointReport(courseId, format);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);

            String fileExtension = getFileExtension(format);
            headers.setContentDispositionFormData("attachment",
                    String.format("knowledge_point_report_%d.%s", courseId, fileExtension));

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(exportData);
        } catch (Exception e) {
            logger.error("导出班级知识点掌握报告失败: " + e.getMessage(), e);
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("导出失败: " + e.getMessage());
        }
    }

    /**
     * 导出课程成绩报表为Excel
     */
    @GetMapping("/course/{courseId}/export")
    public ResponseEntity<?> exportCourseGradeReport(@PathVariable Long courseId) {
        // 参数验证
        if (courseId == null || courseId <= 0) {
            return ResponseEntity.badRequest().body("无效的课程ID");
        }

        try {
            System.out.println("开始导出课程 " + courseId + " 的成绩报表");
            // 优先使用 ReportExportService，如果不可用则使用 GradeReportExportService
            byte[] excelData;
            try {
                excelData = reportExportService.exportCourseGradeReport(courseId);
            } catch (Exception e) {
                logger.warn("ReportExportService 不可用，使用 GradeReportExportService: " + e.getMessage());
                excelData = gradeReportExportService.exportCourseGradeReport(courseId);
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment",
                    String.format("course_grade_report_%d.xlsx", courseId));

            System.out.println("导出成功，文件大小: " + excelData.length + " 字节");
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelData);
        } catch (Exception e) {
            System.err.println("导出失败: " + e.getMessage());
            logger.error("导出课程成绩报表失败: " + e.getMessage(), e);
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("导出失败: " + e.getMessage());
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

    /*
    // 暂时注释掉，因为服务中还没有实现这些方法
    @PostMapping("/multi-course/analysis")
    public ResponseEntity<Map<String, Object>> getMultiCourseGradeAnalysis(@RequestBody List<Long> courseIds) {
        try {
            Map<String, Object> analysis = gradeAnalysisService.getMultiCourseGradeAnalysis(courseIds);
            return ResponseEntity.ok(analysis);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> getGradeAnalysisOverview() {
        try {
            List<Long> allCourseIds = courseRepository.findAll().stream()
                    .map(Course::getCourseId)
                    .collect(Collectors.toList());
            
            Map<String, Object> overview = gradeAnalysisService.getMultiCourseGradeAnalysis(allCourseIds);
            return ResponseEntity.ok(overview);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }
    */
}
