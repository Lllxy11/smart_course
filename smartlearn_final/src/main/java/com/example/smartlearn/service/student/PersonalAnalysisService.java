package com.example.smartlearn.service.student;

import com.example.smartlearn.dto.response.ExtendedKnowledgePointRadarResponse;
import com.example.smartlearn.dto.response.KnowledgePointRadarResponse;
import com.example.smartlearn.dto.response.PersonalAnalysisResponse;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Student;
import com.example.smartlearn.model.StudentAnswer;
import com.example.smartlearn.model.StudentCourse;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.StudentAnswerRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.StudentRepository;
import com.example.smartlearn.service.teacher.GradeAnalysisService;
import com.example.smartlearn.service.ai.EnhancedAiRecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PersonalAnalysisService {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private KnowledgePointRepository knowledgePointRepository;

    @Autowired
    private StudentAnswerRepository studentAnswerRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private GradeAnalysisService gradeAnalysisService;

    @Autowired
    private EnhancedAiRecommendationService enhancedAiRecommendationService;

    /**
     * 获取学生个人分析数据
     */
    public PersonalAnalysisResponse getPersonalAnalysis(Long studentId) {
        // 获取学生信息
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("学生不存在"));

        // 构建响应对象
        PersonalAnalysisResponse response = new PersonalAnalysisResponse();
        response.setStudentId(studentId);
        response.setStudentName(student.getStudentName());

        // 获取学生所有课程
        List<StudentCourse> studentCourses = studentCourseRepository.findByStudentStudentId(studentId);

        // 构建各学科表现数据
        List<PersonalAnalysisResponse.SubjectPerformance> subjectPerformances = new ArrayList<>();

        for (StudentCourse studentCourse : studentCourses) {
            Course course = studentCourse.getCourse();

            PersonalAnalysisResponse.SubjectPerformance performance = new PersonalAnalysisResponse.SubjectPerformance();
            performance.setCourseId(course.getCourseId());
            performance.setCourseName(course.getName());

            // 获取该课程的成绩
            BigDecimal grade = getCourseGrade(studentId, course.getCourseId());
            double score = grade != null ? grade.doubleValue() : 0.0;
            performance.setScore(score);
            performance.setLevel(getGradeLevel(score));

            subjectPerformances.add(performance);
        }

        // 按分数排序
        subjectPerformances.sort(Comparator.comparing(PersonalAnalysisResponse.SubjectPerformance::getScore).reversed());

        response.setSubjectPerformances(subjectPerformances);

        // 生成文字分析
        response.setAnalysisText(generateAnalysisText(subjectPerformances));

        // 生成AI建议
        response.setAiSuggestions(generateAiSuggestions(subjectPerformances));

        // 生成综合评价
        response.setOverallEvaluation(generateOverallEvaluation(subjectPerformances));

        return response;
    }

    /**
     * 获取学生知识点雷达图数据
     *
     * @param studentId 学生ID
     * @return 知识点雷达图数据
     */
    public ExtendedKnowledgePointRadarResponse getKnowledgePointRadarData(Long studentId) {
        // 获取学生信息
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("学生不存在"));

        // 构建响应对象
        ExtendedKnowledgePointRadarResponse response = new ExtendedKnowledgePointRadarResponse();
        response.setStudentId(studentId);
        response.setStudentName(student.getStudentName());

        // 获取学生所有课程
        List<StudentCourse> studentCourses = studentCourseRepository.findByStudentStudentId(studentId);

        // 收集所有知识点
        List<ExtendedKnowledgePointRadarResponse.KnowledgePointMastery> knowledgePointMasteryList = new ArrayList<>();

        for (StudentCourse studentCourse : studentCourses) {
            Course course = studentCourse.getCourse();
            Long courseId = course.getCourseId();

            // 获取该课程的所有知识点
            List<KnowledgePoint> knowledgePoints = knowledgePointRepository.findByCourse_CourseId(courseId);

            // 计算每个知识点的掌握程度
            for (KnowledgePoint kp : knowledgePoints) {
                ExtendedKnowledgePointRadarResponse.KnowledgePointMastery kpData = new ExtendedKnowledgePointRadarResponse.KnowledgePointMastery();
                kpData.setKnowledgePointId(kp.getId());
                kpData.setKnowledgePointName(kp.getName());
                // Note: KnowledgePointMastery doesn't have courseId and courseName fields
                // We'll calculate the mastery level
                double masteryLevel = calculateKnowledgePointMastery(studentId, kp.getId());
                kpData.setMasteryLevel(masteryLevel);
                // For now, we'll set accuracyRate to the same value as masteryLevel
                kpData.setAccuracyRate(masteryLevel);
                // We don't have attemptCount and correctCount data in this context
                kpData.setAttemptCount(0);
                kpData.setCorrectCount(0);

                knowledgePointMasteryList.add(kpData);
            }
        }

        response.setKnowledgePointMasteries(knowledgePointMasteryList);

        return response;
    }

    /**
     * 计算知识点掌握程度
     * 通过分析学生在该知识点相关题目上的答题情况来计算
     */
    private double calculateKnowledgePointMastery(Long studentId, Long knowledgePointId) {
        // 获取与该知识点相关的所有题目
        // 使用现有的findByConditions方法，传入knowledgePointId参数
        List<Question> questions = questionRepository.findByConditions(
                null, // courseId
                knowledgePointId, // knowledgePointId
                null, // type
                null, // difficulty
                null, // keyword
                org.springframework.data.domain.Pageable.unpaged()
        ).getContent();

        if (questions.isEmpty()) {
            return 0.0; // 如果没有相关题目，则无法评估掌握程度
        }

        // 获取学生在这些题目上的答题记录
        List<StudentAnswer> answers = new ArrayList<>();
        for (Question question : questions) {
            List<StudentAnswer> questionAnswers = studentAnswerRepository
                    .findBySubmissionStudentStudentIdAndQuestionId(studentId, question.getId());
            answers.addAll(questionAnswers);
        }

        if (answers.isEmpty()) {
            return 0.0; // 如果没有答题记录，则掌握程度为0
        }

        // 计算正确率作为掌握程度
        long correctCount = answers.stream().filter(StudentAnswer::getIsCorrect).count();
        double masteryLevel = (double) correctCount / answers.size() * 100;

        return Math.min(masteryLevel, 100.0); // 确保不超过100
    }

    /**
     * 获取课程成绩
     */
    private BigDecimal getCourseGrade(Long studentId, Long courseId) {
        try {
            // 使用现有的成绩分析服务来获取成绩
            var gradeAnalysis = gradeAnalysisService.getStudentGradeAnalysis(studentId, courseId);
            return gradeAnalysis.getCurrentGrade();
        } catch (Exception e) {
            System.err.println("获取课程成绩失败: " + e.getMessage());
            return BigDecimal.ZERO;
        }
    }

    /**
     * 根据分数获取等级
     */
    private String getGradeLevel(double score) {
        if (score >= 90) return "优秀";
        else if (score >= 80) return "良好";
        else if (score >= 70) return "中等";
        else if (score >= 60) return "及格";
        else return "不及格";
    }

    /**
     * 生成文字分析
     */
    private List<String> generateAnalysisText(List<PersonalAnalysisResponse.SubjectPerformance> performances) {
        List<String> analysis = new ArrayList<>();

        if (performances.isEmpty()) {
            analysis.add("暂无学科数据");
            return analysis;
        }

        // 找出最强和最弱的学科
        PersonalAnalysisResponse.SubjectPerformance strongest = performances.get(0);
        PersonalAnalysisResponse.SubjectPerformance weakest = performances.get(performances.size() - 1);

        if (strongest != null) {
            analysis.add("您的优势学科是《" + strongest.getCourseName() + "》，得分为" +
                    String.format("%.1f", strongest.getScore()) + "分，等级为" + strongest.getLevel() + "。");
        }

        if (weakest != null && !weakest.equals(strongest)) {
            analysis.add("您需要加强的学科是《" + weakest.getCourseName() + "》，得分为" +
                    String.format("%.1f", weakest.getScore()) + "分，等级为" + weakest.getLevel() + "。");
        }

        // 计算平均分
        double average = performances.stream()
                .mapToDouble(PersonalAnalysisResponse.SubjectPerformance::getScore)
                .average()
                .orElse(0.0);

        analysis.add("您的学科平均分为" + String.format("%.1f", average) + "分。");

        // 分析成绩分布
        long excellentCount = performances.stream().filter(p -> p.getScore() >= 90).count();
        long goodCount = performances.stream().filter(p -> p.getScore() >= 80 && p.getScore() < 90).count();
        long averageCount = performances.stream().filter(p -> p.getScore() >= 70 && p.getScore() < 80).count();
        long passCount = performances.stream().filter(p -> p.getScore() >= 60 && p.getScore() < 70).count();
        long failCount = performances.stream().filter(p -> p.getScore() < 60).count();

        analysis.add("在所有学科中，优秀(" + excellentCount + "门)、良好(" + goodCount + "门)、中等(" + averageCount + "门)、及格(" + passCount + "门)、不及格(" + failCount + "门)。");

        return analysis;
    }

    /**
     * 生成AI建议
     */
    private List<String> generateAiSuggestions(List<PersonalAnalysisResponse.SubjectPerformance> performances) {
        List<String> suggestions = new ArrayList<>();

        if (performances.isEmpty()) {
            // 使用AI生成建议
            String systemPrompt = "你是一个教育专家和学习顾问，擅长分析学生的学习情况并提供个性化的学习建议。";
            String userPrompt = "这是一个刚注册平台还没有任何学习记录的学生，请为他提供一些通用的学习建议，鼓励他开始学习。";
            String aiSuggestion = enhancedAiRecommendationService.generateTeachingSuggestion(systemPrompt, userPrompt);
            suggestions.add(aiSuggestion);
            return suggestions;
        }

        // 构建用于AI分析的详细数据
        StringBuilder performanceDetails = new StringBuilder();
        performanceDetails.append("学生的各科成绩如下：\n");

        for (PersonalAnalysisResponse.SubjectPerformance performance : performances) {
            double score = performance.getScore();
            String courseName = performance.getCourseName();
            performanceDetails.append(String.format("- %s: %.1f分 (%s)\n", courseName, score, performance.getLevel()));
        }

        // 计算平均分
        double average = performances.stream()
                .mapToDouble(PersonalAnalysisResponse.SubjectPerformance::getScore)
                .average()
                .orElse(0.0);
        performanceDetails.append(String.format("\n平均分: %.1f分\n", average));

        // 成绩分布统计
        long excellentCount = performances.stream().filter(p -> p.getScore() >= 90).count();
        long goodCount = performances.stream().filter(p -> p.getScore() >= 80 && p.getScore() < 90).count();
        long averageCount = performances.stream().filter(p -> p.getScore() >= 70 && p.getScore() < 80).count();
        long passCount = performances.stream().filter(p -> p.getScore() >= 60 && p.getScore() < 70).count();
        long failCount = performances.stream().filter(p -> p.getScore() < 60).count();

        performanceDetails.append(String.format("\n成绩分布：\n优秀(%d门)、良好(%d门)、中等(%d门)、及格(%d门)、不及格(%d门)\n",
                excellentCount, goodCount, averageCount, passCount, failCount));

        // 学科平衡性分析
        if (performances.size() > 1) {
            double maxScore = performances.get(0).getScore();
            double minScore = performances.get(performances.size() - 1).getScore();
            double diff = maxScore - minScore;
            performanceDetails.append(String.format("\n学科平衡性：最高分%.1f分，最低分%.1f分，分差%.1f分。\n", maxScore, minScore, diff));
        }

        // 使用AI生成个性化建议
        String systemPrompt = "你是一个教育专家和学习顾问，擅长分析学生的学习情况并提供个性化的学习建议。请基于以下学生成绩数据，为学生提供具体、实用的学习建议。";
        String userPrompt = performanceDetails.toString() + "\n请根据以上数据，为这位学生提供个性化的学习建议，包括：\n1. 对各科成绩的具体分析和提升建议\n2. 总体学习情况评价\n3. 学科平衡发展建议\n4. 学习方法和策略建议";

        String aiSuggestion = enhancedAiRecommendationService.generateTeachingSuggestion(systemPrompt, userPrompt);
        suggestions.add(aiSuggestion);

        return suggestions;
    }

    /**
     * 生成综合评价
     */
    private String generateOverallEvaluation(List<PersonalAnalysisResponse.SubjectPerformance> performances) {
        if (performances.isEmpty()) {
            return "暂无足够的学习数据进行综合评价。";
        }

        // 构建用于AI分析的数据
        StringBuilder performanceDetails = new StringBuilder();
        performanceDetails.append("学生的各科成绩如下：\n");

        for (PersonalAnalysisResponse.SubjectPerformance performance : performances) {
            double score = performance.getScore();
            String courseName = performance.getCourseName();
            performanceDetails.append(String.format("- %s: %.1f分 (%s)\n", courseName, score, performance.getLevel()));
        }

        // 计算平均分
        double average = performances.stream()
                .mapToDouble(PersonalAnalysisResponse.SubjectPerformance::getScore)
                .average()
                .orElse(0.0);
        performanceDetails.append(String.format("\n平均分: %.1f分\n", average));

        // 使用AI生成综合评价
        String systemPrompt = "你是一个教育专家，擅长对学生的学习情况进行全面分析和评价。请基于以下学生成绩数据，为学生提供一个全面、客观的综合评价。";
        String userPrompt = performanceDetails.toString() + "\n请根据以上数据，为这位学生提供一个综合评价，包括：\n1. 学习能力评估\n2. 知识掌握情况分析\n3. 学习习惯和态度评价\n4. 发展潜力预测";

        String aiEvaluation = enhancedAiRecommendationService.generateTeachingSuggestion(systemPrompt, userPrompt);
        return aiEvaluation;
    }
}