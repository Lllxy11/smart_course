package com.example.smartlearn.controller.student;

import com.example.smartlearn.dto.StudentCourseDTO;
import com.example.smartlearn.dto.response.ExtendedKnowledgePointRadarResponse;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.service.student.KnowledgePointRadarService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 学生知识点雷达图分析控制器
 */
@RestController
@RequestMapping("/api/student/analysis")
public class KnowledgePointRadarController {

    @Autowired
    private KnowledgePointRadarService knowledgePointRadarService;
    
    @Autowired
    private StudentCourseRepository studentCourseRepository;

    /**
     * 获取学生知识点掌握情况雷达图数据
     *
     * @param studentId 学生ID
     * @param courseId  课程ID（可选，如果不提供则使用学生的第一门课程）
     * @return 知识点雷达图数据
     */
    @GetMapping("/knowledge-point-radar")
    public ResponseEntity<?> getKnowledgePointRadar(
            @RequestParam Long studentId,
            @RequestParam(required = false) Long courseId) {
        try {
            // 如果没有提供courseId，则自动获取学生的第一门课程
            if (courseId == null) {
                List<StudentCourseDTO> courses = studentCourseRepository.findCourseDTOsByStudentId(studentId);
                if (courses.isEmpty()) {
                    return ResponseEntity.badRequest().body("学生未注册任何课程");
                }
                // 使用第一门课程
                courseId = courses.get(0).getCourseId();
            }
            
            ExtendedKnowledgePointRadarResponse response = knowledgePointRadarService.getKnowledgePointRadarData(studentId, courseId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body("请求处理失败: " + e.getMessage());
        }
    }
}