package com.example.smartlearn.service.student;

import com.example.smartlearn.dto.studentgraph.StudentKnowledgeEdgeDTO;
import com.example.smartlearn.dto.studentgraph.StudentKnowledgeGraphDTO;
import com.example.smartlearn.dto.studentgraph.StudentKnowledgeNodeDTO;
import com.example.smartlearn.dto.studentgraph.StudentResourceDTO;
import com.example.smartlearn.model.ClassResource;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.KnowledgePointResource;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.model.TaskKnowledgePoint;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.KnowledgePointResourceRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.repository.TaskKnowledgePointRepository;
import com.example.smartlearn.repository.VideoEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudentKnowledgeGraphFacade {

    private final KnowledgePointRepository knowledgePointRepository;
    private final StudentCourseRepository studentCourseRepository;
    private final SubmissionRepository submissionRepository;
    private final KnowledgePointResourceRepository knowledgePointResourceRepository;
    private final TaskKnowledgePointRepository taskKnowledgePointRepository;
    private final VideoEventRepository videoEventRepository;

    @Transactional(readOnly = true)
    public StudentKnowledgeGraphDTO getCourseGraph(Long studentId, Long courseId) {
        List<KnowledgePoint> points = knowledgePointRepository.findByCourseCourseId(courseId);
        return buildGraph(points, studentId, List.of(courseId));
    }

    @Transactional(readOnly = true)
    public StudentKnowledgeGraphDTO getGlobalGraph(Long studentId) {
        List<Long> courseIds = studentCourseRepository.findByStudentStudentId(studentId).stream()
                .map(sc -> sc.getCourse().getCourseId())
                .toList();
        List<KnowledgePoint> points;
        if (courseIds.isEmpty()) {
            points = knowledgePointRepository.findAll();
        } else {
            points = courseIds.stream()
                    .map(knowledgePointRepository::findByCourseCourseId)
                    .flatMap(Collection::stream)
                    .toList();
            if (points.isEmpty()) {
                // 课程没有知识点时退回全部知识点，确保前端有数据可视化
                points = knowledgePointRepository.findAll();
            }
        }
        return buildGraph(points, studentId, courseIds);
    }

    private StudentKnowledgeGraphDTO buildGraph(List<KnowledgePoint> points, Long studentId, List<Long> courseIds) {
        Map<Long, String> learningStatusMap = buildLearningStatus(points, studentId);
        List<StudentKnowledgeNodeDTO> nodes = new ArrayList<>();
        List<StudentKnowledgeEdgeDTO> edges = new ArrayList<>();

        int index = 0;
        for (KnowledgePoint kp : points) {
            String nodeId = "kp_" + kp.getId();
            nodes.add(StudentKnowledgeNodeDTO.builder()
                    .id(nodeId)
                    .title(kp.getName())
                    .description(kp.getDescription())
                    .type("knowledge")
                    .courseId(kp.getCourse() != null ? kp.getCourse().getCourseId() : null)
                    .courseIds(courseIds)
                    .positionX(defaultPosition(kp.getPositionX(), index, true))
                    .positionY(defaultPosition(kp.getPositionY(), index, false))
                    .learningStatus(learningStatusMap.getOrDefault(kp.getId(), "learning"))
                    .resources(mapResources(kp.getResources()))
                    .build());
            if (kp.getParentId() != null) {
                edges.add(StudentKnowledgeEdgeDTO.builder()
                        .source("kp_" + kp.getParentId())
                        .target(nodeId)
                        .relationship("prerequisite")
                        .build());
            }
            index++;
        }

        return StudentKnowledgeGraphDTO.builder()
                .nodes(nodes)
                .edges(edges)
                .build();
    }

    /**
     * 基于学生看课件和作业情况判断学习状态
     * 1. 课件观看情况：检查学生是否观看了知识点关联的视频资源
     * 2. 作业提交情况：检查学生是否提交了知识点关联的作业任务
     */
    private Map<Long, String> buildLearningStatus(List<KnowledgePoint> points, Long studentId) {
        Map<Long, String> status = new HashMap<>();
        if (points.isEmpty()) {
            return status;
        }

        for (KnowledgePoint kp : points) {
            double learningScore = calculateLearningScore(kp, studentId);
            
            // 根据学习分数判断状态
            if (learningScore >= 85) {
                status.put(kp.getId(), "mastered");
            } else if (learningScore >= 60) {
                status.put(kp.getId(), "learning");
            } else {
                status.put(kp.getId(), "weak");
            }
        }
        
        return status;
    }

    /**
     * 计算知识点的学习分数（0-100）
     * 基于课件观看情况和作业提交情况
     */
    private double calculateLearningScore(KnowledgePoint knowledgePoint, Long studentId) {
        double score = 0.0;
        int totalWeight = 0;

        // 1. 课件观看情况（权重：60%）
        double resourceScore = calculateResourceScore(knowledgePoint.getId(), studentId);
        score += resourceScore * 0.6;
        totalWeight += 60;

        // 2. 作业提交情况（权重：40%）
        double taskScore = calculateTaskScore(knowledgePoint.getId(), studentId);
        score += taskScore * 0.4;
        totalWeight += 40;

        return Math.min(100.0, score);
    }

    /**
     * 计算课件观看分数（0-100）
     * 基于学生观看知识点关联的视频资源的进度
     */
    private double calculateResourceScore(Long knowledgePointId, Long studentId) {
        // 获取知识点关联的所有资源
        List<KnowledgePointResource> kpResources = knowledgePointResourceRepository
                .findAssociationsWithResourceByPointId(knowledgePointId);

        if (kpResources.isEmpty()) {
            // 如果没有关联资源，返回50分（中等分数）
            return 50.0;
        }

        double totalScore = 0.0;
        int videoResourceCount = 0;
        int otherResourceCount = 0;

        for (KnowledgePointResource kpr : kpResources) {
            ClassResource resource = kpr.getResource();
            if (resource == null) {
                continue;
            }

            // 对于视频资源，检查观看进度
            if (resource.getType() == ClassResource.ResourceType.video) {
                videoResourceCount++;
                Integer maxProgress = videoEventRepository.findMaxProgressByStudentAndResource(
                        studentId, resource.getResourceId());
                Integer duration = resource.getDuration();

                if (maxProgress != null && duration != null && duration > 0) {
                    // 观看进度百分比
                    double progressRate = (double) maxProgress / duration * 100;
                    // 如果观看进度 >= 80%，认为已观看
                    if (progressRate >= 80) {
                        totalScore += 100;
                    } else {
                        // 观看进度不足，按比例给分
                        totalScore += progressRate;
                    }
                } else {
                    // 没有观看记录，给0分
                    totalScore += 0;
                }
            } else {
                // 对于非视频资源（ppt, pdf, doc），暂时无法判断观看情况
                // 如果有访问记录功能，可以在这里添加
                // 目前给一个基础分数（假设已查看）
                otherResourceCount++;
                totalScore += 30; // 给30分作为基础分
            }
        }

        // 计算平均分
        int totalResources = videoResourceCount + otherResourceCount;
        if (totalResources == 0) {
            return 0.0;
        }

        return totalScore / totalResources;
    }

    /**
     * 计算作业提交分数（0-100）
     * 基于学生提交知识点关联的作业任务的情况和得分
     */
    private double calculateTaskScore(Long knowledgePointId, Long studentId) {
        // 获取知识点关联的所有任务
        List<TaskKnowledgePoint> taskKnowledgePoints = taskKnowledgePointRepository
                .findByKnowledgePointId(knowledgePointId);

        if (taskKnowledgePoints.isEmpty()) {
            // 如果没有关联任务，返回50分（中等分数）
            return 50.0;
        }

        double totalScore = 0.0;
        int taskCount = 0;

        for (TaskKnowledgePoint tkp : taskKnowledgePoints) {
            Task task = tkp.getTask();
            if (task == null) {
                continue;
            }

            // 只统计作业类型的任务（HOMEWORK）
            if (task.getType() != Task.TaskType.HOMEWORK) {
                continue;
            }

            taskCount++;

            // 查找学生对该任务的提交记录
            List<Submission> submissions = submissionRepository
                    .findByStudentStudentIdAndTaskId(studentId, task.getId());

            if (submissions.isEmpty()) {
                // 没有提交，给0分
                totalScore += 0;
            } else {
                // 有提交，根据得分计算分数
                Submission latestSubmission = submissions.get(submissions.size() - 1);
                BigDecimal grade = latestSubmission.getGrade();

                if (grade != null) {
                    // 使用作业得分作为分数
                    totalScore += grade.doubleValue();
                } else {
                    // 已提交但未评分，给50分（中等分数）
                    totalScore += 50;
                }
            }
        }

        // 计算平均分
        if (taskCount == 0) {
            return 0.0;
        }

        return totalScore / taskCount;
    }

    private double defaultPosition(Double pos, int index, boolean isX) {
        if (pos != null) {
            return pos;
        }
        int spacing = 220;
        return (index % 5) * spacing + (isX ? 200 : 180) + (index / 5) * 60;
    }

    private List<StudentResourceDTO> mapResources(List<KnowledgePointResource> kpResources) {
        if (kpResources == null || kpResources.isEmpty()) {
            return Collections.emptyList();
        }
        return kpResources.stream()
                .map(KnowledgePointResource::getResource)
                .filter(Objects::nonNull)
                .map(this::toResource)
                .toList();
    }

    private StudentResourceDTO toResource(ClassResource res) {
        return StudentResourceDTO.builder()
                .id(res.getResourceId() != null ? res.getResourceId().longValue() : null)
                .name(res.getName())
                .type(res.getType() != null ? res.getType().name() : "resource")
                .build();
    }
}
