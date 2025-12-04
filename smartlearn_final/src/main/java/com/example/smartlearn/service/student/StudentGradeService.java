package com.example.smartlearn.service.student;

import com.example.smartlearn.dto.response.GradeAnalysisResponse;
import com.example.smartlearn.model.StudentCourse;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.service.teacher.GradeAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 学生端成绩分析服务
 * 只暴露学生个人成绩分析相关方法
 */
@Service
public class StudentGradeService {

    @Autowired
    private GradeAnalysisService gradeAnalysisService;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    private String getGradeLevel(double score) {
        if (score >= 90) return "优秀";
        else if (score >= 80) return "良好";
        else if (score >= 70) return "中等";
        else if (score >= 60) return "及格";
        else return "不及格";
    }

    /**
     * 获取学生个人成绩分析（只允许查自己的成绩）
     */
    public GradeAnalysisResponse getPersonalGradeAnalysis(Long studentId, Long courseId) {
        System.out.println("[StudentGradeService] 查询成绩: studentId=" + studentId + ", courseId=" + courseId);
        try {
            GradeAnalysisResponse result = gradeAnalysisService.getStudentGradeAnalysis(studentId, courseId);
            System.out.println("[StudentGradeService] 查询成功: " + result);
            return result;
        } catch (Exception e) {
            System.err.println("[StudentGradeService] 查询异常: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    /**
     * 获取学生综合成绩分析（所有课程）
     */
    public GradeAnalysisResponse getOverallGradeAnalysis(Long studentId) {
        System.out.println("[StudentGradeService] 查询综合成绩: studentId=" + studentId);
        try {
            List<StudentCourse> studentCourses = studentCourseRepository.findByStudentStudentId(studentId);
            if (studentCourses.isEmpty()) {
                GradeAnalysisResponse emptyResponse = new GradeAnalysisResponse();
                emptyResponse.setStudentId(studentId);
                emptyResponse.setCurrentGrade(BigDecimal.ZERO);
                emptyResponse.setGradePercentage(0.0);
                emptyResponse.setGradeLevel("暂无数据");
                return emptyResponse;
            }

            GradeAnalysisResponse overallResponse = new GradeAnalysisResponse();
            overallResponse.setStudentId(studentId);
            overallResponse.setStudentName(studentCourses.get(0).getStudent().getStudentName());
            overallResponse.setCourseId(null);
            overallResponse.setCourseName("综合成绩分析");

            BigDecimal totalGrade = BigDecimal.ZERO;
            BigDecimal maxTotalGrade = BigDecimal.ZERO;
            int courseCount = 0;

            List<GradeAnalysisResponse.GradeTrendData> allGradeTrends = new ArrayList<>();
            Map<String, GradeAnalysisResponse.TaskTypeGrade> allTaskTypeGrades = new HashMap<>();
            int totalCompletedTasks = 0;
            int totalTasks = 0;

            for (StudentCourse studentCourse : studentCourses) {
                Long courseId = studentCourse.getCourse().getCourseId();
                try {
                    GradeAnalysisResponse courseAnalysis = gradeAnalysisService.getStudentGradeAnalysis(studentId, courseId);

                    if (courseAnalysis.getCurrentGrade() != null) {
                        totalGrade = totalGrade.add(courseAnalysis.getCurrentGrade());
                        maxTotalGrade = maxTotalGrade.add(courseAnalysis.getMaxGrade() != null ? courseAnalysis.getMaxGrade() : BigDecimal.valueOf(100));
                        courseCount++;
                    }

                    if (courseAnalysis.getGradeTrend() != null) {
                        allGradeTrends.addAll(courseAnalysis.getGradeTrend());
                    }

                    if (courseAnalysis.getTaskTypeGrades() != null) {
                        for (Map.Entry<String, GradeAnalysisResponse.TaskTypeGrade> entry : courseAnalysis.getTaskTypeGrades().entrySet()) {
                            String taskType = entry.getKey();
                            GradeAnalysisResponse.TaskTypeGrade taskGrade = entry.getValue();

                            if (allTaskTypeGrades.containsKey(taskType)) {
                                GradeAnalysisResponse.TaskTypeGrade existing = allTaskTypeGrades.get(taskType);
                                BigDecimal newAvg = existing.getAverageScore().add(taskGrade.getAverageScore()).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
                                existing.setAverageScore(newAvg);
                                existing.setTaskCount(existing.getTaskCount() + taskGrade.getTaskCount());
                                existing.setCompletionRate((existing.getCompletionRate() + taskGrade.getCompletionRate()) / 2);
                            } else {
                                allTaskTypeGrades.put(taskType, taskGrade);
                            }
                        }
                    }

                    if (courseAnalysis.getStatistics() != null) {
                        totalCompletedTasks += courseAnalysis.getStatistics().getCompletedTasks();
                        totalTasks += courseAnalysis.getStatistics().getTotalTasks();
                    }
                } catch (Exception e) {
                    System.err.println("[StudentGradeService] 获取课程分析时出错 courseId=" + courseId + ": " + e.getMessage());
                }
            }

            if (courseCount > 0) {
                BigDecimal averageGrade = totalGrade.divide(BigDecimal.valueOf(courseCount), 2, RoundingMode.HALF_UP);
                overallResponse.setCurrentGrade(averageGrade);
                overallResponse.setMaxGrade(BigDecimal.valueOf(100));
                double percentage = averageGrade.doubleValue();
                overallResponse.setGradePercentage(percentage);
                overallResponse.setGradeLevel(getGradeLevel(percentage));
            } else {
                overallResponse.setCurrentGrade(BigDecimal.ZERO);
                overallResponse.setMaxGrade(BigDecimal.valueOf(100));
                overallResponse.setGradePercentage(0.0);
                overallResponse.setGradeLevel("暂无数据");
            }

            allGradeTrends.sort(Comparator.comparing(GradeAnalysisResponse.GradeTrendData::getDate));
            overallResponse.setGradeTrend(allGradeTrends);
            overallResponse.setTaskTypeGrades(allTaskTypeGrades);

            GradeAnalysisResponse.GradeStatistics stats = new GradeAnalysisResponse.GradeStatistics();
            stats.setCompletedTasks(totalCompletedTasks);
            stats.setTotalTasks(totalTasks);
            stats.setCompletionRate(totalTasks > 0 ? (double) totalCompletedTasks / totalTasks * 100 : 0.0);
            overallResponse.setStatistics(stats);

            return overallResponse;
        } catch (Exception e) {
            System.err.println("[StudentGradeService] 综合成绩查询异常: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }
}
