package com.example.smartlearn.service.teacher;

import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.StudentAnswerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 题目推荐服务
 * 基于历史答题数据推荐高频考点和易错题目
 */
@Service
@Transactional(readOnly = true)
public class QuestionRecommendationService {

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private StudentAnswerRepository studentAnswerRepository;

    @Autowired
    private CourseRepository courseRepository;

    /**
     * 智能推荐题目
     * @param courseId 课程ID
     * @param teacherId 教师ID（用于权限验证）
     * @param count 推荐数量
     * @param recommendationType 推荐类型：HIGH_FREQUENCY（高频考点）、ERROR_PRONE（易错题目）
     */
    public List<Question> recommendQuestions(Long courseId, Long teacherId,
                                             Integer count, String recommendationType) {
        // 验证权限
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("课程不存在"));
        if (!course.getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限查看此课程的推荐题目");
        }

        List<Question> recommended = new ArrayList<>();

        if ("HIGH_FREQUENCY".equals(recommendationType)) {
            // 推荐高频考点题目（被使用次数多的题目）
            recommended = recommendHighFrequencyQuestions(courseId, count);
        } else if ("ERROR_PRONE".equals(recommendationType)) {
            // 推荐易错题目（错误率高的题目）
            recommended = recommendErrorProneQuestions(courseId, count);
        } else {
            // 默认推荐高频考点
            recommended = recommendHighFrequencyQuestions(courseId, count);
        }

        return recommended;
    }

    /**
     * 推荐高频考点题目
     */
    private List<Question> recommendHighFrequencyQuestions(Long courseId, Integer count) {
        // 获取课程下的所有题目
        List<Question> questions = questionRepository.findByCourseCourseId(courseId);

        // 按使用次数排序
        questions.sort((q1, q2) -> {
            Long count1 = quizRepository.countQuizzesByQuestionId(q1.getId());
            Long count2 = quizRepository.countQuizzesByQuestionId(q2.getId());
            return Long.compare(count2 != null ? count2 : 0, count1 != null ? count1 : 0);
        });

        return questions.stream()
                .limit(count != null ? count : 10)
                .collect(Collectors.toList());
    }

    /**
     * 推荐易错题目
     */
    private List<Question> recommendErrorProneQuestions(Long courseId, Integer count) {
        // 获取课程下的所有题目
        List<Question> questions = questionRepository.findByCourseCourseId(courseId);

        // 计算每个题目的错误率并排序
        questions.sort((q1, q2) -> {
            double errorRate1 = calculateErrorRate(q1.getId());
            double errorRate2 = calculateErrorRate(q2.getId());
            return Double.compare(errorRate2, errorRate1); // 错误率高的在前
        });

        return questions.stream()
                .limit(count != null ? count : 10)
                .collect(Collectors.toList());
    }

    /**
     * 计算题目的错误率
     */
    private double calculateErrorRate(Long questionId) {
        Long totalAttempts = studentAnswerRepository.countByQuestionId(questionId);
        if (totalAttempts == null || totalAttempts == 0) {
            return 0.0;
        }

        Long wrongAttempts = studentAnswerRepository.countWrongByQuestionId(questionId);
        if (wrongAttempts == null) {
            return 0.0;
        }

        return (double) wrongAttempts / totalAttempts * 100;
    }
}

