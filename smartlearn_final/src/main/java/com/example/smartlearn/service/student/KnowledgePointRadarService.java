package com.example.smartlearn.service.student;

import com.example.smartlearn.dto.response.ExtendedKnowledgePointRadarResponse;
import com.example.smartlearn.model.*;
import com.example.smartlearn.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 知识点雷达图分析服务
 */
@Service
public class KnowledgePointRadarService {

    @Autowired
    private StudentAnswerRepository studentAnswerRepository;

    @Autowired
    private KnowledgePointRepository knowledgePointRepository;

    @Autowired
    private CourseRepository courseRepository;
    
    @Autowired
    private StudentRepository studentRepository;

    /**
     * 获取学生知识点掌握情况雷达图数据
     *
     * @param studentId 学生ID
     * @param courseId  课程ID
     * @return 知识点雷达图数据
     * @throws RuntimeException 当课程不存在时抛出异常
     */
    public ExtendedKnowledgePointRadarResponse getKnowledgePointRadarData(Long studentId, Long courseId) {
        try {
            System.out.println("开始获取学生知识点掌握情况: studentId=" + studentId + ", courseId=" + courseId);
            
            // 获取课程信息
            Course course = courseRepository.findById(courseId)
                    .orElseThrow(() -> new RuntimeException("课程未找到，ID: " + courseId));
            System.out.println("找到课程: " + course.getName());
            
            // 获取学生信息
            Student student = studentRepository.findById(studentId)
                    .orElseThrow(() -> new RuntimeException("学生未找到，ID: " + studentId));
            System.out.println("找到学生: " + student.getStudentName());

            // 获取该课程的所有知识点
            List<KnowledgePoint> knowledgePoints = knowledgePointRepository.findByCourse_CourseId(courseId);
            System.out.println("课程知识点数量: " + (knowledgePoints != null ? knowledgePoints.size() : 0));
            
            // 如果没有知识点，记录警告信息
            if (knowledgePoints == null || knowledgePoints.isEmpty()) {
                System.out.println("警告：课程ID " + courseId + " 下没有找到知识点");
                knowledgePoints = Collections.emptyList();
            }

            // 创建响应对象
            ExtendedKnowledgePointRadarResponse response = new ExtendedKnowledgePointRadarResponse();
            response.setStudentId(studentId);
            response.setStudentName(student.getStudentName());
            response.setCourseId(courseId);
            response.setCourseName(course.getName());
            
            // 计算每个知识点的掌握情况
            List<ExtendedKnowledgePointRadarResponse.KnowledgePointMastery> masteries = new ArrayList<>();
            for (KnowledgePoint kp : knowledgePoints) {
                if (kp != null) {
                    System.out.println("处理知识点: " + kp.getName() + " (ID: " + kp.getId() + ")");
                    ExtendedKnowledgePointRadarResponse.KnowledgePointMastery mastery = calculateKnowledgePointMastery(studentId, kp);
                    masteries.add(mastery);
                    System.out.println("知识点掌握情况: " + mastery.getKnowledgePointName() + 
                                     ", 掌握度: " + mastery.getMasteryLevel() + 
                                     ", 正确率: " + mastery.getAccuracyRate() +
                                     ", 作答次数: " + mastery.getAttemptCount());
                }
            }
            
            // 确保knowledgePointMasteries不会为null
            response.setKnowledgePointMasteries(masteries != null ? masteries : new ArrayList<>());
            System.out.println("总共处理了 " + masteries.size() + " 个知识点");
            
            return response;
        } catch (Exception e) {
            System.err.println("获取知识点雷达图数据时发生错误: " + e.getMessage());
            e.printStackTrace();
            
            // 返回默认响应而不是抛出异常
            ExtendedKnowledgePointRadarResponse response = new ExtendedKnowledgePointRadarResponse();
            response.setStudentId(studentId);
            response.setStudentName("未知学生");
            response.setCourseId(courseId);
            response.setCourseName("未知课程");
            response.setKnowledgePointMasteries(new ArrayList<>());
            return response;
        }
    }

    /**
     * 计算单个知识点的掌握情况
     *
     * @param studentId       学生ID
     * @param knowledgePoint  知识点
     * @return 知识点掌握情况
     */
    private ExtendedKnowledgePointRadarResponse.KnowledgePointMastery calculateKnowledgePointMastery(Long studentId, KnowledgePoint knowledgePoint) {
        // 创建掌握情况对象
        ExtendedKnowledgePointRadarResponse.KnowledgePointMastery mastery = new ExtendedKnowledgePointRadarResponse.KnowledgePointMastery();
        
        if (knowledgePoint == null) {
            mastery.setKnowledgePointId(0L);
            mastery.setKnowledgePointName("未知知识点");
            mastery.setMasteryLevel(0.0);
            mastery.setAccuracyRate(0.0);
            mastery.setAttemptCount(0);
            mastery.setCorrectCount(0);
            return mastery;
        }
        
        mastery.setKnowledgePointId(knowledgePoint.getId());
        mastery.setKnowledgePointName(knowledgePoint.getName() != null ? knowledgePoint.getName() : "未知知识点");

        try {
            System.out.println("查询学生答题记录: studentId=" + studentId + ", knowledgePointId=" + knowledgePoint.getId());
            
            // 获取该学生在该知识点下的所有答题记录
            List<StudentAnswer> studentAnswers = studentAnswerRepository
                    .findByStudentIdAndKnowledgePointId(studentId, knowledgePoint.getId());
            
            System.out.println("找到答题记录数量: " + (studentAnswers != null ? studentAnswers.size() : 0));

            // 计算统计数据
            int attemptCount = 0;
            int correctCount = 0;
            
            if (studentAnswers != null && !studentAnswers.isEmpty()) {
                attemptCount = studentAnswers.size();
                correctCount = (int) studentAnswers.stream()
                        .filter(answer -> answer != null && Boolean.TRUE.equals(answer.getCorrect()))
                        .count();
                System.out.println("正确答题数量: " + correctCount);
            }

            // 计算正确率
            double accuracyRate = attemptCount > 0 ? (double) correctCount / attemptCount * 100 : 0.0;

            // 计算掌握程度（这里简单地使用正确率作为掌握程度，实际项目中可以使用更复杂的算法）
            double masteryLevel = accuracyRate;

            mastery.setMasteryLevel(masteryLevel);
            mastery.setAccuracyRate(accuracyRate);
            mastery.setAttemptCount(attemptCount);
            mastery.setCorrectCount(correctCount);
            
            System.out.println("计算结果: attemptCount=" + attemptCount + ", correctCount=" + correctCount + 
                             ", accuracyRate=" + accuracyRate + ", masteryLevel=" + masteryLevel);
        } catch (Exception e) {
            System.err.println("计算知识点掌握情况时发生错误: " + e.getMessage());
            e.printStackTrace();
            // 设置默认值
            mastery.setMasteryLevel(0.0);
            mastery.setAccuracyRate(0.0);
            mastery.setAttemptCount(0);
            mastery.setCorrectCount(0);
        }

        return mastery;
    }
}