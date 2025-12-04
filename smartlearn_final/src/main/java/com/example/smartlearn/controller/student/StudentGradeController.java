package com.example.smartlearn.controller.student;

import com.example.smartlearn.dto.response.GradeAnalysisResponse;
import com.example.smartlearn.service.student.StudentGradeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 学生成绩控制器
 * 基于现有表结构，无需创建新表
 */
@RestController
@RequestMapping("/api/student/grade")
public class StudentGradeController {

    @Autowired
    private StudentGradeService studentGradeService;

    /**
     * 获取学生个人成绩分析（针对特定课程）
     */
    @GetMapping("/analysis/{courseId}")
    public ResponseEntity<GradeAnalysisResponse> getPersonalGradeAnalysis(
            @PathVariable Long courseId,
            @RequestParam Long studentId) {
        try {
            System.out.println("[StudentGradeController] 收到个人成绩分析请求: studentId=" + studentId + ", courseId=" + courseId);
            GradeAnalysisResponse analysis = studentGradeService.getPersonalGradeAnalysis(studentId, courseId);
            System.out.println("[StudentGradeController] 个人成绩分析请求处理完成");
            return ResponseEntity.ok(analysis);
        } catch (Exception e) {
            System.err.println("[StudentGradeController] 个人成绩分析请求处理异常: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().build();
        }
    }
    
    /**
     * 获取学生综合成绩分析（所有课程）
     */
    @GetMapping("/analysis/overall")
    public ResponseEntity<GradeAnalysisResponse> getOverallGradeAnalysis(
            @RequestParam Long studentId) {
        try {
            System.out.println("[StudentGradeController] 收到综合成绩分析请求: studentId=" + studentId);
            
            // 验证参数
            if (studentId == null) {
                System.err.println("[StudentGradeController] studentId参数为空");
                return ResponseEntity.badRequest().body(null);
            }
            
            GradeAnalysisResponse analysis = studentGradeService.getOverallGradeAnalysis(studentId);
            System.out.println("[StudentGradeController] 综合成绩分析请求处理完成");
            return ResponseEntity.ok(analysis);
        } catch (Exception e) {
            System.err.println("[StudentGradeController] 综合成绩分析请求处理异常: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body(null);
        }
    }
}
