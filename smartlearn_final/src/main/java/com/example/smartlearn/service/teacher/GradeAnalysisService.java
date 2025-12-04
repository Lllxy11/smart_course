package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.response.*;
import com.example.smartlearn.model.*;
import com.example.smartlearn.repository.*;
import com.example.smartlearn.service.ai.EnhancedAiRecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 成绩分析服务
 * 基于现有表结构，无需创建新表
 */
@Service
@Transactional
public class GradeAnalysisService {

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private KnowledgePointRepository knowledgePointRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private StudentAnswerRepository studentAnswerRepository;

    @Autowired
    private EnhancedAiRecommendationService enhancedAiRecommendationService;

    /**
     * 获取学生成绩分析
     */
    public GradeAnalysisResponse getStudentGradeAnalysis(Long studentId, Long courseId) {
        // 获取学生和课程信息
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("学生不存在"));
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        // 获取该课程的所有任务
        List<Task> tasks = taskRepository.findByCourseCourseId(courseId);

        // 获取学生的所有提交记录
        List<Submission> submissions = submissionRepository.findByStudentStudentIdAndTaskCourseCourseId(studentId, courseId);

        // 构建成绩分析响应
        GradeAnalysisResponse response = new GradeAnalysisResponse();
        response.setStudentId(studentId);
        response.setStudentName(student.getStudentName());
        response.setCourseId(courseId);
        response.setCourseName(course.getName());

        // 优先使用 student_course.final_grade 字段
        BigDecimal finalGrade = getStudentFinalGrade(studentId, courseId);
        if (finalGrade == null) {
            finalGrade = calculateTotalGrade(submissions, tasks);
        }
        if (finalGrade == null) {
            finalGrade = BigDecimal.ZERO;
        }
        response.setCurrentGrade(finalGrade);
        response.setMaxGrade(BigDecimal.valueOf(100));

        // 计算成绩百分比
        response.setGradePercentage(finalGrade.doubleValue());
        response.setGradeLevel(getGradeLevel(finalGrade.doubleValue()));

        // 计算班级排名
        calculateClassRank(response, courseId, finalGrade);

        // 重新构建成绩趋势 gradeTrend
        List<GradeAnalysisResponse.GradeTrendData> gradeTrend = new ArrayList<>();
        for (Task task : tasks) {
            BigDecimal taskMaxScore = getTaskMaxScore(task);
            // 查找学生的提交记录
            Optional<Submission> submission = submissions.stream()
                    .filter(s -> s.getTask().getId().equals(task.getId()))
                    .findFirst();
            if (submission.isPresent() && submission.get().getGrade() != null) {
                BigDecimal score = submission.get().getGrade();
                GradeAnalysisResponse.GradeTrendData trendData = new GradeAnalysisResponse.GradeTrendData();
                trendData.setDate(submission.get().getSubmittedAt());
                trendData.setTaskTitle(task.getTitle());
                trendData.setScore(score);
                trendData.setMaxScore(taskMaxScore);
                trendData.setTaskType(task.getType().name());
                trendData.setPercentage(score.divide(taskMaxScore, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100)).doubleValue());
                gradeTrend.add(trendData);
            }
        }
        gradeTrend.sort(Comparator.comparing(GradeAnalysisResponse.GradeTrendData::getDate));
        response.setGradeTrend(gradeTrend);

        // 计算各任务类型成绩分布
        response.setTaskTypeGrades(calculateTaskTypeGrades(submissions, tasks));

        // 计算统计信息
        response.setStatistics(calculateGradeStatistics(submissions, tasks));

        // 生成学习建议
        response.setLearningSuggestions(generateLearningSuggestions(response));

        // 设置主响应体的完成度
        response.setCompletionRate(response.getStatistics() != null ? response.getStatistics().getCompletionRate() : null);

        return response;
    }

    /**
     * 获取课程成绩报表
     */
    public CourseGradeReportResponse getCourseGradeReport(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        // 获取课程的所有学生
        List<StudentCourse> studentCourses = studentCourseRepository.findByCourseCourseId(courseId, Pageable.unpaged()).getContent();
        List<Task> tasks = taskRepository.findByCourseCourseId(courseId);

        CourseGradeReportResponse response = new CourseGradeReportResponse();
        response.setCourseId(courseId);
        response.setCourseName(course.getName());
        response.setCourseCode(course.getCode());
        response.setTeacherName("教师"); // 由于Course模型只有teacherId，这里暂时使用固定值
        response.setGeneratedAt(LocalDateTime.now());

        // 构建学生成绩列表
        List<CourseGradeReportResponse.StudentGradeInfo> studentGrades = new ArrayList<>();
        List<BigDecimal> allGrades = new ArrayList<>();

        for (StudentCourse studentCourse : studentCourses) {
            Student student = studentCourse.getStudent();
            CourseGradeReportResponse.StudentGradeInfo studentGrade = new CourseGradeReportResponse.StudentGradeInfo();
            studentGrade.setStudentId(student.getStudentId());
            studentGrade.setStudentName(student.getStudentName());
            studentGrade.setStudentNumber(student.getStudentId().toString());

            // 优先使用student_course表中的final_grade，如果没有则计算
            BigDecimal finalGrade = getStudentFinalGrade(student.getStudentId(), courseId);
            if (finalGrade == null) {
                // 计算学生总成绩（100分制）
                BigDecimal totalGrade = BigDecimal.ZERO;
                BigDecimal maxGrade = BigDecimal.ZERO;
                int completedTasks = 0;

                for (Task task : tasks) {
                    BigDecimal taskMaxScore = getTaskMaxScore(task);
                    maxGrade = maxGrade.add(taskMaxScore);

                    Optional<Submission> submission = submissionRepository
                            .findByStudentStudentIdAndTaskId(student.getStudentId(), task.getId())
                            .stream().findFirst();

                    if (submission.isPresent() && submission.get().getGrade() != null) {
                        BigDecimal score = submission.get().getGrade();
                        totalGrade = totalGrade.add(score);
                        completedTasks++;
                    }
                }

                // 转换为100分制
                if (maxGrade.compareTo(BigDecimal.ZERO) > 0) {
                    finalGrade = totalGrade.divide(maxGrade, 2, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100));
                } else {
                    finalGrade = BigDecimal.ZERO;
                }
            }

            // 获取任务详情
            int completedTasks = 0;
            List<CourseGradeReportResponse.TaskGradeDetail> taskGrades = new ArrayList<>();

            for (Task task : tasks) {
                BigDecimal taskMaxScore = getTaskMaxScore(task);

                Optional<Submission> submission = submissionRepository
                        .findByStudentStudentIdAndTaskId(student.getStudentId(), task.getId())
                        .stream().findFirst();

                CourseGradeReportResponse.TaskGradeDetail taskGrade = new CourseGradeReportResponse.TaskGradeDetail();
                taskGrade.setTaskId(task.getId());
                taskGrade.setTaskTitle(task.getTitle());
                taskGrade.setTaskType(task.getType().name());
                taskGrade.setDueDate(task.getDueDate());
                taskGrade.setMaxScore(taskMaxScore);

                if (submission.isPresent()) {
                    taskGrade.setSubmittedAt(submission.get().getSubmittedAt());
                    if (submission.get().getGrade() != null) {
                        BigDecimal score = submission.get().getGrade();
                        taskGrade.setScore(score);
                        taskGrade.setPercentage(score.divide(taskMaxScore, 4, RoundingMode.HALF_UP)
                                .multiply(BigDecimal.valueOf(100)).doubleValue());
                        completedTasks++;
                        taskGrade.setStatus("completed");
                    } else {
                        taskGrade.setStatus("submitted");
                    }
                } else {
                    taskGrade.setStatus("not_submitted");
                }
                taskGrades.add(taskGrade);
            }

            studentGrade.setTotalGrade(finalGrade);
            studentGrade.setMaxGrade(BigDecimal.valueOf(100));
            studentGrade.setCompletedTasks(completedTasks);
            int totalTasks = tasks.size();
            studentGrade.setTotalTasks(totalTasks);
            studentGrade.setTaskGrades(taskGrades);

            studentGrade.setGradePercentage(finalGrade.doubleValue());
            studentGrade.setGradeLevel(getGradeLevel(finalGrade.doubleValue()));
            studentGrade.setCompletionRate(calculateCompletionRate(completedTasks, totalTasks));
            allGrades.add(finalGrade);

            studentGrades.add(studentGrade);
        }

        // 计算排名
        allGrades.sort(Collections.reverseOrder());
        for (CourseGradeReportResponse.StudentGradeInfo studentGrade : studentGrades) {
            int rank = allGrades.indexOf(studentGrade.getTotalGrade()) + 1;
            studentGrade.setRank(rank);
        }

        response.setStudentGrades(studentGrades);

        // 计算课程统计信息
        response.setCourseStatistics(calculateCourseStatistics(studentGrades, tasks));

        // 计算任务统计信息
        response.setTaskStatistics(calculateTaskStatistics(tasks, studentCourses));

        return response;
    }

    /**
     * 获取任务最大分数
     */
    private BigDecimal getTaskMaxScore(Task task) {
        if (task.getType() == Task.TaskType.QUIZ && task.getQuiz() != null) {
            return BigDecimal.valueOf(task.getQuiz().getTotalPoints());
        } else {
            // 默认作业满分100分
            return BigDecimal.valueOf(100);
        }
    }

    /**
     * 获取学生在课程中的最终成绩（优先从student_course表获取）
     */
    private BigDecimal getStudentFinalGrade(Long studentId, Long courseId) {
        try {
            Optional<StudentCourse> studentCourse = studentCourseRepository
                    .findByCourseIdAndStudentId(courseId, studentId);

            if (studentCourse.isPresent() && studentCourse.get().getFinalGrade() != null
                    && !studentCourse.get().getFinalGrade().trim().isEmpty()) {
                return new BigDecimal(studentCourse.get().getFinalGrade().trim());
            }
        } catch (Exception e) {
            // 如果转换失败，返回null，使用计算方式
            System.out.println("转换finalGrade失败: " + e.getMessage());
        }
        return null;
    }

    /**
     * 计算课程总成绩（100分制）
     */
    private BigDecimal calculateTotalGrade(List<Submission> submissions, List<Task> tasks) {
        if (tasks.isEmpty()) {
            return BigDecimal.ZERO;
        }

        BigDecimal totalScore = BigDecimal.ZERO;
        BigDecimal totalMaxScore = BigDecimal.ZERO;

        for (Task task : tasks) {
            BigDecimal taskMaxScore = getTaskMaxScore(task);
            totalMaxScore = totalMaxScore.add(taskMaxScore);

            // 查找学生的提交记录
            Optional<Submission> submission = submissions.stream()
                    .filter(s -> s.getTask().getId().equals(task.getId()))
                    .findFirst();

            if (submission.isPresent() && submission.get().getGrade() != null) {
                totalScore = totalScore.add(submission.get().getGrade());
            }
        }

        // 转换为100分制
        if (totalMaxScore.compareTo(BigDecimal.ZERO) > 0) {
            return totalScore.divide(totalMaxScore, 2, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
        }

        return BigDecimal.ZERO;
    }

    /**
     * 计算班级排名
     */
    private void calculateClassRank(GradeAnalysisResponse response, Long courseId, BigDecimal totalScore) {
        List<StudentCourse> studentCourses = studentCourseRepository.findByCourseCourseId(courseId, Pageable.unpaged()).getContent();
        List<BigDecimal> allGrades = new ArrayList<>();

        for (StudentCourse studentCourse : studentCourses) {
            List<Task> tasks = taskRepository.findByCourseCourseId(courseId);
            List<Submission> studentSubmissions = submissionRepository.findByStudentStudentIdAndTaskCourseCourseId(
                    studentCourse.getStudent().getStudentId(), courseId);

            // 使用100分制计算学生成绩
            BigDecimal studentGrade = calculateTotalGrade(studentSubmissions, tasks);
            allGrades.add(studentGrade);
        }

        allGrades.sort(Collections.reverseOrder());
        int rank = allGrades.indexOf(totalScore) + 1;

        response.setClassRank(rank);
        response.setTotalStudents(studentCourses.size());
    }

    /**
     * 计算各任务类型成绩分布
     */
    private Map<String, GradeAnalysisResponse.TaskTypeGrade> calculateTaskTypeGrades(
            List<Submission> submissions, List<Task> tasks) {
        Map<String, List<Submission>> typeSubmissions = submissions.stream()
                .collect(Collectors.groupingBy(s -> s.getTask().getType().name()));

        Map<String, GradeAnalysisResponse.TaskTypeGrade> result = new HashMap<>();

        for (Map.Entry<String, List<Submission>> entry : typeSubmissions.entrySet()) {
            String taskType = entry.getKey();
            List<Submission> typeSubs = entry.getValue();

            GradeAnalysisResponse.TaskTypeGrade taskTypeGrade = new GradeAnalysisResponse.TaskTypeGrade();
            taskTypeGrade.setTaskType(taskType);
            taskTypeGrade.setTaskCount(typeSubs.size());

            BigDecimal totalScore = BigDecimal.ZERO;
            BigDecimal maxScore = BigDecimal.ZERO;
            int completedCount = 0;

            for (Submission submission : typeSubs) {
                BigDecimal taskMaxScore = getTaskMaxScore(submission.getTask());
                maxScore = maxScore.add(taskMaxScore);

                if (submission.getGrade() != null) {
                    totalScore = totalScore.add(submission.getGrade());
                    completedCount++;
                }
            }

            taskTypeGrade.setMaxScore(maxScore);
            if (completedCount > 0) {
                taskTypeGrade.setAverageScore(totalScore.divide(BigDecimal.valueOf(completedCount), 2, RoundingMode.HALF_UP));
            }
            taskTypeGrade.setCompletionRate((double) completedCount / typeSubs.size() * 100);

            result.put(taskType, taskTypeGrade);
        }

        return result;
    }

    /**
     * 计算成绩统计信息
     */
    private GradeAnalysisResponse.GradeStatistics calculateGradeStatistics(
            List<Submission> submissions, List<Task> tasks) {
        GradeAnalysisResponse.GradeStatistics statistics = new GradeAnalysisResponse.GradeStatistics();

        List<BigDecimal> grades = submissions.stream()
                .filter(s -> s.getGrade() != null)
                .map(Submission::getGrade)
                .collect(Collectors.toList());

        if (!grades.isEmpty()) {
            BigDecimal sum = grades.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            statistics.setAverageGrade(sum.divide(BigDecimal.valueOf(grades.size()), 2, RoundingMode.HALF_UP));
            statistics.setHighestGrade(Collections.max(grades));
            statistics.setLowestGrade(Collections.min(grades));

            // 计算标准差
            BigDecimal mean = statistics.getAverageGrade();
            BigDecimal variance = grades.stream()
                    .map(grade -> grade.subtract(mean).pow(2))
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(grades.size()), 4, RoundingMode.HALF_UP);
            statistics.setStandardDeviation(BigDecimal.valueOf(Math.sqrt(variance.doubleValue())));
        }

        statistics.setCompletedTasks(grades.size());
        int totalTasks = tasks.size();
        statistics.setTotalTasks(totalTasks);
        statistics.setCompletionRate(calculateCompletionRate(grades.size(), totalTasks));

        // 计算成绩分布
        Map<String, Integer> distribution = new HashMap<>();
        distribution.put("优秀", 0);
        distribution.put("良好", 0);
        distribution.put("中等", 0);
        distribution.put("及格", 0);
        distribution.put("不及格", 0);

        for (BigDecimal grade : grades) {
            // 修复：避免 getGrade() 为 null 导致 NPE
            Optional<Submission> submissionOpt = submissions.stream()
                    .filter(s -> s.getGrade() != null && s.getGrade().equals(grade))
                    .findFirst();
            if (submissionOpt.isPresent()) {
                Submission submission = submissionOpt.get();
                BigDecimal taskMaxScore = getTaskMaxScore(submission.getTask());
                double percentage = grade.divide(taskMaxScore, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100)).doubleValue();

                if (percentage >= 90) distribution.put("优秀", distribution.get("优秀") + 1);
                else if (percentage >= 80) distribution.put("良好", distribution.get("良好") + 1);
                else if (percentage >= 70) distribution.put("中等", distribution.get("中等") + 1);
                else if (percentage >= 60) distribution.put("及格", distribution.get("及格") + 1);
                else distribution.put("不及格", distribution.get("不及格") + 1);
            }
        }

        statistics.setGradeDistribution(distribution);

        return statistics;
    }

    private double calculateCompletionRate(int completedCount, int totalCount) {
        if (totalCount <= 0) {
            return 0D;
        }
        return (double) completedCount / totalCount * 100;
    }

    /**
     * 生成学习建议
     */
    private List<String> generateLearningSuggestions(GradeAnalysisResponse analysis) {
        // 构建用于AI分析的详细数据
        StringBuilder analysisDetails = new StringBuilder();
        analysisDetails.append("学生成绩分析报告：\n");
        analysisDetails.append(String.format("总成绩: %.2f分 (%s)\n", analysis.getGradePercentage(), analysis.getGradeLevel()));
        analysisDetails.append(String.format("班级排名: %d/%d\n", analysis.getClassRank(), analysis.getTotalStudents()));
        
        // 添加成绩趋势信息
        if (analysis.getGradeTrend() != null && !analysis.getGradeTrend().isEmpty()) {
            analysisDetails.append("\n成绩趋势:\n");
            for (GradeAnalysisResponse.GradeTrendData trend : analysis.getGradeTrend()) {
                analysisDetails.append(String.format("- %s (%s): %.2f分\n", 
                    trend.getTaskTitle(), trend.getTaskType(), trend.getScore().doubleValue()));
            }
        }
        
        // 添加任务类型成绩分布
        if (analysis.getTaskTypeGrades() != null && !analysis.getTaskTypeGrades().isEmpty()) {
            analysisDetails.append("\n各任务类型成绩分布:\n");
            for (Map.Entry<String, GradeAnalysisResponse.TaskTypeGrade> entry : analysis.getTaskTypeGrades().entrySet()) {
                GradeAnalysisResponse.TaskTypeGrade grade = entry.getValue();
                analysisDetails.append(String.format("- %s: 平均分%.2f, 完成率%.1f%%\n", 
                    getTaskTypeName(entry.getKey()), 
                    grade.getAverageScore() != null ? grade.getAverageScore().doubleValue() : 0.0,
                    grade.getCompletionRate()));
            }
        }
        
        // 添加统计信息
        if (analysis.getStatistics() != null) {
            GradeAnalysisResponse.GradeStatistics stats = analysis.getStatistics();
            analysisDetails.append(String.format("\n统计信息:\n"));
            analysisDetails.append(String.format("平均分: %.2f\n", stats.getAverageGrade() != null ? stats.getAverageGrade().doubleValue() : 0.0));
            analysisDetails.append(String.format("最高分: %.2f\n", stats.getHighestGrade() != null ? stats.getHighestGrade().doubleValue() : 0.0));
            analysisDetails.append(String.format("最低分: %.2f\n", stats.getLowestGrade() != null ? stats.getLowestGrade().doubleValue() : 0.0));
            analysisDetails.append(String.format("标准差: %.2f\n", stats.getStandardDeviation() != null ? stats.getStandardDeviation().doubleValue() : 0.0));
            analysisDetails.append(String.format("任务完成率: %.1f%%\n", stats.getCompletionRate()));
            
            // 添加成绩分布
            if (stats.getGradeDistribution() != null) {
                analysisDetails.append("\n成绩分布:\n");
                for (Map.Entry<String, Integer> distEntry : stats.getGradeDistribution().entrySet()) {
                    analysisDetails.append(String.format("- %s: %d人\n", distEntry.getKey(), distEntry.getValue()));
                }
            }
        }
        
        // 使用AI生成个性化学习建议
        String systemPrompt = "你是一个教育专家和学习顾问，擅长分析学生的学习情况并提供个性化的学习建议。请基于以下学生成绩分析数据，为学生提供具体、实用的学习建议。";
        String userPrompt = analysisDetails.toString() + "\n请根据以上数据，为这位学生提供个性化的学习建议，包括：\n1. 总体学习情况评价\n2. 各科目/任务类型的表现分析和提升建议\n3. 学习方法和策略建议\n4. 短期和长期学习目标设定";
        
        String aiSuggestion = enhancedAiRecommendationService.generateTeachingSuggestion(systemPrompt, userPrompt);
        
        // 将AI生成的建议拆分为要点列表
        List<String> suggestions = new ArrayList<>();
        if (aiSuggestion != null && !aiSuggestion.isEmpty()) {
            // 按行分割建议
            String[] lines = aiSuggestion.split("\n");
            for (String line : lines) {
                String trimmedLine = line.trim();
                // 过滤掉空行和标题行
                if (!trimmedLine.isEmpty() && !trimmedLine.matches("^[\\d\\.\\s]*建议.*") && !trimmedLine.matches("^\\d+\\..*")) {
                    suggestions.add(trimmedLine);
                }
            }
            
            // 如果按行分割没有得到合适的结果，就作为一个整体添加
            if (suggestions.isEmpty()) {
                suggestions.add(aiSuggestion);
            }
        } else {
            // 如果AI建议生成失败，使用默认建议
            suggestions.add("建议加强基础知识的学习，多做练习巩固已学知识。");
            suggestions.add("请按时完成所有作业，提高任务完成率。");
        }
        
        return suggestions;
    }

    /**
     * 获取成绩等级
     */
    private String getGradeLevel(double percentage) {
        if (percentage >= 90) return "优秀";
        else if (percentage >= 80) return "良好";
        else if (percentage >= 70) return "中等";
        else if (percentage >= 60) return "及格";
        else return "不及格";
    }

    /**
     * 获取任务类型中文名称
     */
    private String getTaskTypeName(String taskType) {
        switch (taskType) {
            case "QUIZ": return "测验";
            case "ASSIGNMENT": return "作业";
            case "PROJECT": return "项目";
            default: return taskType;
        }
    }

    /**
     * 计算课程统计信息
     */
    private CourseGradeReportResponse.CourseStatistics calculateCourseStatistics(
            List<CourseGradeReportResponse.StudentGradeInfo> studentGrades, List<Task> tasks) {
        CourseGradeReportResponse.CourseStatistics statistics = new CourseGradeReportResponse.CourseStatistics();

        statistics.setTotalStudents(studentGrades.size());
        statistics.setEnrolledStudents(studentGrades.size());

        List<BigDecimal> grades = studentGrades.stream()
                .map(CourseGradeReportResponse.StudentGradeInfo::getTotalGrade)
                .collect(Collectors.toList());

        if (!grades.isEmpty()) {
            BigDecimal sum = grades.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            statistics.setClassAverage(sum.divide(BigDecimal.valueOf(grades.size()), 2, RoundingMode.HALF_UP));
            statistics.setHighestGrade(Collections.max(grades));
            statistics.setLowestGrade(Collections.min(grades));

            // 计算标准差
            BigDecimal mean = statistics.getClassAverage();
            BigDecimal variance = grades.stream()
                    .map(grade -> grade.subtract(mean).pow(2))
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(grades.size()), 4, RoundingMode.HALF_UP);
            statistics.setStandardDeviation(BigDecimal.valueOf(Math.sqrt(variance.doubleValue())));
        }

        // 计算成绩分布
        Map<String, Integer> distribution = new HashMap<>();
        distribution.put("优秀", 0);
        distribution.put("良好", 0);
        distribution.put("中等", 0);
        distribution.put("及格", 0);
        distribution.put("不及格", 0);

        for (CourseGradeReportResponse.StudentGradeInfo studentGrade : studentGrades) {
            if (studentGrade.getGradeLevel() != null) {
                distribution.put(studentGrade.getGradeLevel(), distribution.get(studentGrade.getGradeLevel()) + 1);
            }
        }

        statistics.setGradeDistribution(distribution);

        return statistics;
    }

    /**
     * 计算任务统计信息
     */
    private List<CourseGradeReportResponse.TaskStatistics> calculateTaskStatistics(
            List<Task> tasks, List<StudentCourse> studentCourses) {
        List<CourseGradeReportResponse.TaskStatistics> taskStatistics = new ArrayList<>();

        for (Task task : tasks) {
            CourseGradeReportResponse.TaskStatistics statistics = new CourseGradeReportResponse.TaskStatistics();
            statistics.setTaskId(task.getId());
            statistics.setTaskTitle(task.getTitle());
            statistics.setTaskType(task.getType().name());
            statistics.setDueDate(task.getDueDate());
            statistics.setTotalStudents(studentCourses.size());
            statistics.setMaxScore(getTaskMaxScore(task));

            List<Submission> taskSubmissions = new ArrayList<>();
            for (StudentCourse studentCourse : studentCourses) {
                List<Submission> submissions = submissionRepository
                        .findByStudentStudentIdAndTaskId(studentCourse.getStudent().getStudentId(), task.getId());
                taskSubmissions.addAll(submissions);
            }

            statistics.setSubmittedStudents(taskSubmissions.size());

            List<BigDecimal> scores = taskSubmissions.stream()
                    .filter(s -> s.getGrade() != null)
                    .map(Submission::getGrade)
                    .collect(Collectors.toList());

            statistics.setCompletedStudents(scores.size());

            if (!scores.isEmpty()) {
                BigDecimal sum = scores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                statistics.setAverageScore(sum.divide(BigDecimal.valueOf(scores.size()), 2, RoundingMode.HALF_UP));

                BigDecimal maxScore = getTaskMaxScore(task);
                double averagePercentage = sum.divide(BigDecimal.valueOf(scores.size()), 4, RoundingMode.HALF_UP)
                        .divide(maxScore, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100)).doubleValue();
                statistics.setAveragePercentage(averagePercentage);
            }

            statistics.setCompletionRate((double) taskSubmissions.size() / studentCourses.size() * 100);

            taskStatistics.add(statistics);
        }

        return taskStatistics;
    }

    /**
     * 获取班级成绩分布数据
     */
    public ClassGradeDistributionResponse getClassGradeDistribution(Long courseId) {
        // 获取课程信息
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        // 获取课程的所有学生
        List<StudentCourse> studentCourses = studentCourseRepository.findByCourseCourseId(courseId, Pageable.unpaged()).getContent();
        
        ClassGradeDistributionResponse response = new ClassGradeDistributionResponse();
        response.setCourseId(courseId);
        response.setCourseName(course.getName());
        response.setTeacherId(course.getTeacherId());
        response.setTotalStudents(studentCourses.size());

        // 计算每个学生的总成绩
        List<BigDecimal> allGrades = new ArrayList<>();
        List<Task> tasks = taskRepository.findByCourseCourseId(courseId);

        for (StudentCourse studentCourse : studentCourses) {
            List<Submission> submissions = submissionRepository.findByStudentStudentIdAndTaskCourseCourseId(
                    studentCourse.getStudent().getStudentId(), courseId);
            
            BigDecimal totalGrade = calculateTotalGrade(submissions, tasks);
            allGrades.add(totalGrade);
        }

        if (!allGrades.isEmpty()) {
            // 计算基本统计数据
            Collections.sort(allGrades);
            response.setAverageGrade(allGrades.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(allGrades.size()), 2, RoundingMode.HALF_UP));
            response.setHighestGrade(Collections.max(allGrades));
            response.setLowestGrade(Collections.min(allGrades));
            
            // 计算中位数
            int size = allGrades.size();
            BigDecimal medianGrade = (size % 2 == 0) ?
                    allGrades.get(size / 2 - 1).add(allGrades.get(size / 2)).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP) :
                    allGrades.get(size / 2);
            response.setMedianGrade(medianGrade);
            
            // 计算标准差
            BigDecimal mean = response.getAverageGrade();
            BigDecimal variance = allGrades.stream()
                    .map(grade -> grade.subtract(mean).pow(2))
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(allGrades.size()), 4, RoundingMode.HALF_UP);
            response.setStandardDeviation(BigDecimal.valueOf(Math.sqrt(variance.doubleValue())));

            // 计算成绩分布（按分数段）
            Map<String, Integer> gradeDistribution = new LinkedHashMap<>();
            gradeDistribution.put("90-100", 0);
            gradeDistribution.put("80-89", 0);
            gradeDistribution.put("70-79", 0);
            gradeDistribution.put("60-69", 0);
            gradeDistribution.put("0-59", 0);

            for (BigDecimal grade : allGrades) {
                double gradeValue = grade.doubleValue();
                if (gradeValue >= 90) {
                    gradeDistribution.put("90-100", gradeDistribution.get("90-100") + 1);
                } else if (gradeValue >= 80) {
                    gradeDistribution.put("80-89", gradeDistribution.get("80-89") + 1);
                } else if (gradeValue >= 70) {
                    gradeDistribution.put("70-79", gradeDistribution.get("70-79") + 1);
                } else if (gradeValue >= 60) {
                    gradeDistribution.put("60-69", gradeDistribution.get("60-69") + 1);
                } else {
                    gradeDistribution.put("0-59", gradeDistribution.get("0-59") + 1);
                }
            }
            response.setGradeDistribution(gradeDistribution);

            // 构建成绩区间数据（用于直方图）
            List<ClassGradeDistributionResponse.GradeRange> gradeRanges = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : gradeDistribution.entrySet()) {
                ClassGradeDistributionResponse.GradeRange range = new ClassGradeDistributionResponse.GradeRange();
                range.setRange(entry.getKey());
                range.setCount(entry.getValue());
                range.setPercentage(entry.getValue() * 100.0 / allGrades.size());
                gradeRanges.add(range);
            }
            response.setGradeRanges(gradeRanges);
        }

        return response;
    }

    /**
     * 获取班级成绩趋势数据
     */
    public ClassGradeTrendResponse getClassGradeTrend(Long courseId) {
        // 获取课程信息
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        // 获取课程的所有学生
        List<StudentCourse> studentCourses = studentCourseRepository.findByCourseCourseId(courseId, Pageable.unpaged()).getContent();
        List<Task> tasks = taskRepository.findByCourseCourseId(courseId);
        
        ClassGradeTrendResponse response = new ClassGradeTrendResponse();
        response.setCourseId(courseId);
        response.setCourseName(course.getName());
        response.setTeacherId(course.getTeacherId());
        response.setTotalStudents(studentCourses.size());

        // 按任务计算班级成绩趋势
        List<ClassGradeTrendResponse.GradeTrendData> trendData = new ArrayList<>();
        
        for (Task task : tasks) {
            ClassGradeTrendResponse.GradeTrendData data = new ClassGradeTrendResponse.GradeTrendData();
            data.setDate(task.getDueDate());
            data.setTaskTitle(task.getTitle());
            data.setTaskType(task.getType().name());
            data.setTaskCount(1);
            data.setTotalStudents(studentCourses.size());

            // 获取该任务的所有提交
            List<Submission> taskSubmissions = new ArrayList<>();
            for (StudentCourse studentCourse : studentCourses) {
                List<Submission> submissions = submissionRepository
                        .findByStudentStudentIdAndTaskId(studentCourse.getStudent().getStudentId(), task.getId());
                taskSubmissions.addAll(submissions);
            }

            data.setCompletedStudents(taskSubmissions.size());

            if (!taskSubmissions.isEmpty()) {
                List<BigDecimal> scores = taskSubmissions.stream()
                        .filter(s -> s.getGrade() != null)
                        .map(Submission::getGrade)
                        .collect(Collectors.toList());

                if (!scores.isEmpty()) {
                    data.setAverageGrade(scores.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                            .divide(BigDecimal.valueOf(scores.size()), 2, RoundingMode.HALF_UP));
                    data.setHighestGrade(Collections.max(scores));
                    data.setLowestGrade(Collections.min(scores));
                    
                    // 计算中位数
                    Collections.sort(scores);
                    int size = scores.size();
                    BigDecimal medianGrade = (size % 2 == 0) ?
                            scores.get(size / 2 - 1).add(scores.get(size / 2)).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP) :
                            scores.get(size / 2);
                    data.setMedianGrade(medianGrade);
                }
            }

            data.setCompletionRate((double) taskSubmissions.size() / studentCourses.size() * 100);
            trendData.add(data);
        }

        // 按日期排序
        trendData.sort(Comparator.comparing(ClassGradeTrendResponse.GradeTrendData::getDate));
        response.setTrendData(trendData);

        return response;
    }

    /**
     * 获取班级知识点掌握热力图数据
     */
    public KnowledgePointHeatmapResponse getClassKnowledgePointMasteryHeatmap(Long courseId) {
        // 获取课程信息
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        // 获取课程的所有学生
        List<StudentCourse> studentCourses = studentCourseRepository.findByCourseCourseId(courseId, Pageable.unpaged()).getContent();
        
        KnowledgePointHeatmapResponse response = new KnowledgePointHeatmapResponse();
        response.setCourseId(courseId);
        response.setCourseName(course.getName());
        response.setTeacherId(course.getTeacherId());
        response.setTeacherName("教师"); // 临时设置，实际应该从数据库获取教师姓名
        response.setTotalStudents(studentCourses.size());

        // 获取课程的所有知识点
        List<KnowledgePoint> knowledgePoints = knowledgePointRepository.findByCourseCourseId(courseId);
        
        // 计算每个知识点的掌握数据
        List<KnowledgePointHeatmapResponse.KnowledgePointMasteryData> masteryDataList = new ArrayList<>();
        
        for (KnowledgePoint kp : knowledgePoints) {
            KnowledgePointHeatmapResponse.KnowledgePointMasteryData masteryData = 
                new KnowledgePointHeatmapResponse.KnowledgePointMasteryData();
            masteryData.setKnowledgePointId(kp.getId());
            masteryData.setKnowledgePointName(kp.getName());
            masteryData.setPositionX(kp.getPositionX());
            masteryData.setPositionY(kp.getPositionY());
            
            // 获取与该知识点相关的所有题目
            List<Question> questions = questionRepository.findByConditions(
                courseId, 
                kp.getId(), 
                null, 
                null, 
                null, 
                Pageable.unpaged()
            ).getContent();
            
            if (!questions.isEmpty()) {
                // 计算知识点掌握统计数据
                List<Double> masteryLevels = new ArrayList<>();
                int masteredStudents = 0;
                int errorCount = 0;
                int totalAnswerRecords = 0;
                
                for (StudentCourse studentCourse : studentCourses) {
                    Long studentId = studentCourse.getStudent().getStudentId();
                    
                    // 获取学生在该知识点相关题目上的答题记录
                    List<StudentAnswer> answers = new ArrayList<>();
                    for (Question question : questions) {
                        List<StudentAnswer> questionAnswers = studentAnswerRepository
                            .findBySubmissionStudentStudentIdAndQuestionId(studentId, question.getId());
                        answers.addAll(questionAnswers);
                    }
                    
                    if (!answers.isEmpty()) {
                        totalAnswerRecords += answers.size();
                        // 计算该学生对该知识点的掌握程度
                        long correctCount = answers.stream()
                            .filter(answer -> answer.getIsCorrect() != null && answer.getIsCorrect())
                            .count();
                        double masteryLevel = (double) correctCount / answers.size() * 100;
                        masteryLevels.add(masteryLevel);
                        
                        // 统计掌握该知识点的学生数（掌握程度>=60%）
                        if (masteryLevel >= 60) {
                            masteredStudents++;
                        }
                        
                        // 统计错误人数
                        long wrongCount = answers.stream()
                            .filter(answer -> answer.getIsCorrect() != null && !answer.getIsCorrect())
                            .count();
                        errorCount += wrongCount;
                    }
                }
                
                if (!masteryLevels.isEmpty()) {
                    // 计算平均掌握程度
                    double averageMastery = masteryLevels.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
                    masteryData.setAverageMasteryLevel(averageMastery);
                    
                    // 计算最高和最低掌握程度
                    masteryData.setHighestMasteryLevel(Collections.max(masteryLevels));
                    masteryData.setLowestMasteryLevel(Collections.min(masteryLevels));
                    
                    // 设置掌握率
                    masteryData.setMasteredStudents(masteredStudents);
                    masteryData.setTotalStudents(studentCourses.size());
                    masteryData.setMasteryRate((double) masteredStudents / studentCourses.size() * 100);
                    
                    // 设置错误率和错误人数
                    masteryData.setErrorCount(errorCount);
                    if (totalAnswerRecords > 0) {
                        masteryData.setErrorRate((double) errorCount / totalAnswerRecords * 100);
                    } else {
                        masteryData.setErrorRate(0.0);
                    }
                } else {
                    // 如果没有答题记录，设置默认值
                    masteryData.setAverageMasteryLevel(0.0);
                    masteryData.setHighestMasteryLevel(0.0);
                    masteryData.setLowestMasteryLevel(0.0);
                    masteryData.setMasteredStudents(0);
                    masteryData.setTotalStudents(studentCourses.size());
                    masteryData.setMasteryRate(0.0);
                    masteryData.setErrorCount(0);
                    masteryData.setErrorRate(0.0);
                }
                
                // 设置典型题型（取第一个题目的类型）
                if (!questions.isEmpty() && questions.get(0).getType() != null) {
                    masteryData.setTypicalQuestionTypes(questions.get(0).getType().name());
                } else {
                    masteryData.setTypicalQuestionTypes("未知");
                }
            } else {
                // 如果没有相关题目，设置默认值
                masteryData.setAverageMasteryLevel(0.0);
                masteryData.setHighestMasteryLevel(0.0);
                masteryData.setLowestMasteryLevel(0.0);
                masteryData.setMasteredStudents(0);
                masteryData.setTotalStudents(studentCourses.size());
                masteryData.setMasteryRate(0.0);
                masteryData.setErrorCount(0);
                masteryData.setErrorRate(0.0);
                masteryData.setTypicalQuestionTypes("未知");
            }
            
            masteryDataList.add(masteryData);
        }
        
        response.setMasteryData(masteryDataList);

        return response;
    }

    /**
     * 生成学生核心画像
     */
    public StudentProfileResponse generateStudentProfile(Long studentId) {
        // 获取学生信息
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("学生不存在"));

        StudentProfileResponse response = new StudentProfileResponse();
        response.setStudentId(studentId);
        response.setStudentName(student.getStudentName());
        response.setStudentNumber(student.getStudentId().toString());

        // 获取学生的所有课程
        List<StudentCourse> studentCourses = studentCourseRepository.findByStudentStudentId(studentId);
        
        // 计算基本统计信息
        BigDecimal totalScore = BigDecimal.ZERO;
        BigDecimal highestScore = BigDecimal.ZERO;
        BigDecimal lowestScore = BigDecimal.valueOf(100);
        int totalTasks = 0;
        int completedTasks = 0;

        List<StudentProfileResponse.SubjectPerformance> subjectPerformances = new ArrayList<>();
        
        for (StudentCourse studentCourse : studentCourses) {
            Long courseId = studentCourse.getCourse().getCourseId();
            Course course = studentCourse.getCourse();
            
            List<Task> tasks = taskRepository.findByCourseCourseId(courseId);
            List<Submission> submissions = submissionRepository.findByStudentStudentIdAndTaskCourseCourseId(studentId, courseId);
            
            totalTasks += tasks.size();
            
            // 计算该课程的成绩
            BigDecimal courseGrade = calculateTotalGrade(submissions, tasks);
            if (courseGrade.compareTo(BigDecimal.ZERO) > 0) {
                completedTasks += submissions.size();
                
                totalScore = totalScore.add(courseGrade);
                if (courseGrade.compareTo(highestScore) > 0) {
                    highestScore = courseGrade;
                }
                if (courseGrade.compareTo(lowestScore) < 0) {
                    lowestScore = courseGrade;
                }
                
                // 添加学科表现
                StudentProfileResponse.SubjectPerformance subjectPerformance = new StudentProfileResponse.SubjectPerformance();
                subjectPerformance.setCourseId(courseId);
                subjectPerformance.setCourseName(course.getName());
                subjectPerformance.setScore(courseGrade);
                subjectPerformance.setLevel(getGradeLevel(courseGrade.doubleValue()));
                subjectPerformances.add(subjectPerformance);
            }
        }

        response.setTotalTasks(totalTasks);
        response.setCompletedTasks(completedTasks);
        response.setCompletionRate(totalTasks > 0 ? (double) completedTasks / totalTasks * 100 : 0.0);
        
        if (completedTasks > 0) {
            response.setAverageScore(totalScore.divide(BigDecimal.valueOf(completedTasks), 2, RoundingMode.HALF_UP));
            response.setHighestScore(highestScore);
            response.setLowestScore(lowestScore);
        } else {
            response.setAverageScore(BigDecimal.ZERO);
            response.setHighestScore(BigDecimal.ZERO);
            response.setLowestScore(BigDecimal.ZERO);
        }

        response.setSubjectPerformances(subjectPerformances);
        
        // 设置核心画像标签（简化实现）
        List<String> strengths = new ArrayList<>();
        List<String> weaknesses = new ArrayList<>();
        List<String> improvementTrends = new ArrayList<>();
        
        // 根据学科表现设置标签
        for (StudentProfileResponse.SubjectPerformance perf : subjectPerformances) {
            if (perf.getScore().compareTo(BigDecimal.valueOf(90)) >= 0) {
                strengths.add(perf.getCourseName());
            } else if (perf.getScore().compareTo(BigDecimal.valueOf(60)) < 0) {
                weaknesses.add(perf.getCourseName());
            }
        }
        
        response.setStrengths(strengths);
        response.setWeaknesses(weaknesses);
        response.setImprovementTrends(improvementTrends);
        
        // 设置知识点掌握情况（简化实现）
        response.setKnowledgePointMasteries(new ArrayList<>());

        return response;
    }

    /**
     * 生成教学复盘表
     */
    public TeachingReviewResponse generateTeachingReview(Long courseId) {
        // 获取课程信息
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("课程不存在"));

        // 获取课程的所有学生
        List<StudentCourse> studentCourses = studentCourseRepository.findByCourseCourseId(courseId, Pageable.unpaged()).getContent();
        List<Task> tasks = taskRepository.findByCourseCourseId(courseId);
        
        TeachingReviewResponse response = new TeachingReviewResponse();
        response.setCourseId(courseId);
        response.setCourseName(course.getName());
        response.setTeacherId(course.getTeacherId());
        response.setGeneratedAt(LocalDateTime.now());

        // 计算班级整体表现
        TeachingReviewResponse.ClassPerformance classPerformance = new TeachingReviewResponse.ClassPerformance();
        classPerformance.setTotalStudents(studentCourses.size());
        
        List<BigDecimal> allGrades = new ArrayList<>();
        int completedStudents = 0;
        
        for (StudentCourse studentCourse : studentCourses) {
            List<Submission> submissions = submissionRepository.findByStudentStudentIdAndTaskCourseCourseId(
                    studentCourse.getStudent().getStudentId(), courseId);
            
            BigDecimal totalGrade = calculateTotalGrade(submissions, tasks);
            if (totalGrade.compareTo(BigDecimal.ZERO) > 0) {
                allGrades.add(totalGrade);
                completedStudents++;
            }
        }
        
        classPerformance.setCompletedStudents(completedStudents);
        classPerformance.setCompletionRate(studentCourses.size() > 0 ? (double) completedStudents / studentCourses.size() * 100 : 0.0);
        
        if (!allGrades.isEmpty()) {
            classPerformance.setClassAverage(allGrades.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(allGrades.size()), 2, RoundingMode.HALF_UP));
            classPerformance.setHighestScore(Collections.max(allGrades));
            classPerformance.setLowestScore(Collections.min(allGrades));
        } else {
            classPerformance.setClassAverage(BigDecimal.ZERO);
            classPerformance.setHighestScore(BigDecimal.ZERO);
            classPerformance.setLowestScore(BigDecimal.ZERO);
        }
        
        response.setClassPerformance(classPerformance);

        // 设置班级薄弱知识点（简化实现）
        response.setWeakKnowledgePoints(new ArrayList<>());
        
        // 设置学生分层情况（完整实现）
        List<TeachingReviewResponse.StudentLayer> studentLayers = calculateStudentLayers(studentCourses, allGrades);
        response.setStudentLayers(studentLayers);
        
        // 设置教学建议（简化实现）
        List<TeachingReviewResponse.TeachingSuggestion> teachingSuggestions = new ArrayList<>();
        
        TeachingReviewResponse.TeachingSuggestion suggestion1 = new TeachingReviewResponse.TeachingSuggestion();
        suggestion1.setCategory("知识点教学");
        suggestion1.setSuggestion("加强基础知识点的讲解和练习");
        suggestion1.setPriority("high");
        teachingSuggestions.add(suggestion1);
        
        TeachingReviewResponse.TeachingSuggestion suggestion2 = new TeachingReviewResponse.TeachingSuggestion();
        suggestion2.setCategory("分层教学");
        suggestion2.setSuggestion("针对不同层次学生制定差异化教学策略");
        suggestion2.setPriority("medium");
        teachingSuggestions.add(suggestion2);
        
        response.setTeachingSuggestions(teachingSuggestions);

        return response;
    }

    /**
     * 计算学生分层情况
     */
    private List<TeachingReviewResponse.StudentLayer> calculateStudentLayers(
            List<StudentCourse> studentCourses, List<BigDecimal> allGrades) {
        List<TeachingReviewResponse.StudentLayer> studentLayers = new ArrayList<>();
        
        if (studentCourses.isEmpty() || allGrades.isEmpty()) {
            // 如果没有学生或成绩数据，返回默认分层
            TeachingReviewResponse.StudentLayer excellentLayer = new TeachingReviewResponse.StudentLayer();
            excellentLayer.setLayerName("优秀层");
            excellentLayer.setCharacteristics(Arrays.asList("成绩优异", "学习主动性强"));
            excellentLayer.setStudentCount(0);
            excellentLayer.setPercentage(0.0);
            excellentLayer.setAverageScore(BigDecimal.ZERO);
            studentLayers.add(excellentLayer);
            
            TeachingReviewResponse.StudentLayer goodLayer = new TeachingReviewResponse.StudentLayer();
            goodLayer.setLayerName("良好层");
            goodLayer.setCharacteristics(Arrays.asList("成绩稳定", "有提升空间"));
            goodLayer.setStudentCount(0);
            goodLayer.setPercentage(0.0);
            goodLayer.setAverageScore(BigDecimal.ZERO);
            studentLayers.add(goodLayer);
            
            TeachingReviewResponse.StudentLayer attentionLayer = new TeachingReviewResponse.StudentLayer();
            attentionLayer.setLayerName("需关注层");
            attentionLayer.setCharacteristics(Arrays.asList("基础薄弱", "需要重点关注"));
            attentionLayer.setStudentCount(0);
            attentionLayer.setPercentage(0.0);
            attentionLayer.setAverageScore(BigDecimal.ZERO);
            studentLayers.add(attentionLayer);
            
            return studentLayers;
        }
        
        // 按成绩分层（优秀：>=85，良好：70-84，需关注：<70）
        List<BigDecimal> excellentGrades = new ArrayList<>();
        List<BigDecimal> goodGrades = new ArrayList<>();
        List<BigDecimal> attentionGrades = new ArrayList<>();
        
        for (BigDecimal grade : allGrades) {
            if (grade.compareTo(BigDecimal.valueOf(85)) >= 0) {
                excellentGrades.add(grade);
            } else if (grade.compareTo(BigDecimal.valueOf(70)) >= 0) {
                goodGrades.add(grade);
            } else {
                attentionGrades.add(grade);
            }
        }
        
        // 优秀层
        TeachingReviewResponse.StudentLayer excellentLayer = new TeachingReviewResponse.StudentLayer();
        excellentLayer.setLayerName("优秀层");
        excellentLayer.setCharacteristics(Arrays.asList("成绩优异", "学习主动性强"));
        excellentLayer.setStudentCount(excellentGrades.size());
        excellentLayer.setPercentage((double) excellentGrades.size() / studentCourses.size() * 100);
        if (!excellentGrades.isEmpty()) {
            excellentLayer.setAverageScore(excellentGrades.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(excellentGrades.size()), 2, RoundingMode.HALF_UP));
        } else {
            excellentLayer.setAverageScore(BigDecimal.ZERO);
        }
        studentLayers.add(excellentLayer);
        
        // 良好层
        TeachingReviewResponse.StudentLayer goodLayer = new TeachingReviewResponse.StudentLayer();
        goodLayer.setLayerName("良好层");
        goodLayer.setCharacteristics(Arrays.asList("成绩稳定", "有提升空间"));
        goodLayer.setStudentCount(goodGrades.size());
        goodLayer.setPercentage((double) goodGrades.size() / studentCourses.size() * 100);
        if (!goodGrades.isEmpty()) {
            goodLayer.setAverageScore(goodGrades.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(goodGrades.size()), 2, RoundingMode.HALF_UP));
        } else {
            goodLayer.setAverageScore(BigDecimal.ZERO);
        }
        studentLayers.add(goodLayer);
        
        // 需关注层
        TeachingReviewResponse.StudentLayer attentionLayer = new TeachingReviewResponse.StudentLayer();
        attentionLayer.setLayerName("需关注层");
        attentionLayer.setCharacteristics(Arrays.asList("基础薄弱", "需要重点关注"));
        attentionLayer.setStudentCount(attentionGrades.size());
        attentionLayer.setPercentage((double) attentionGrades.size() / studentCourses.size() * 100);
        if (!attentionGrades.isEmpty()) {
            attentionLayer.setAverageScore(attentionGrades.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(attentionGrades.size()), 2, RoundingMode.HALF_UP));
        } else {
            attentionLayer.setAverageScore(BigDecimal.ZERO);
        }
        studentLayers.add(attentionLayer);
        
        return studentLayers;
    }

}
