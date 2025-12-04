package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.QuizQuestionRequest;
import com.example.smartlearn.dto.request.QuizRequest;
import com.example.smartlearn.dto.response.QuizDetailResponse;
import com.example.smartlearn.dto.response.QuizResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.TeacherRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 该服务类用于组卷管理的业务逻辑处理。
 * 包括试卷的创建、查询、更新、删除以及题目管理等功能。
 */
@Service
@Transactional
public class QuizService {

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private com.example.smartlearn.repository.TaskRepository taskRepository;

    /**
     * 创建新试卷
     * 该功能用于组卷管理的试卷创建功能
     */
    public QuizResponse createQuiz(QuizRequest request) {
        // 验证创建者是否存在
        Teacher creator = teacherRepository.findById(request.getCreatorId())
                .orElseThrow(() -> new ResourceNotFoundException("教师不存在"));

        // 验证课程是否存在
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("课程不存在"));

        // 创建试卷实体
        Quiz quiz = new Quiz();
        quiz.setTitle(request.getTitle());
        quiz.setCreator(creator);
        quiz.setCourse(course);
        quiz.setTotalPoints(request.getTotalPoints());

        // 保存试卷
        Quiz savedQuiz = quizRepository.save(quiz);

        return new QuizResponse(savedQuiz);
    }

    /**
     * 根据ID获取试卷详情
     * 该功能用于组卷管理的试卷详情查看功能
     */
    public QuizDetailResponse getQuizById(Long quizId, Long teacherId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));

        // 验证权限：只能查看自己创建的试卷
        if (!quiz.getCreator().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限查看此试卷");
        }

        return new QuizDetailResponse(quiz);
    }

    /**
     * 更新试卷基本信息
     * 该功能用于组卷管理的试卷编辑功能
     */
    public QuizResponse updateQuiz(Long quizId, QuizRequest request, Long teacherId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));

        // 验证权限：只能修改自己创建的试卷
        if (!quiz.getCreator().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限修改此试卷");
        }

        // 验证课程是否存在（如果提供了courseId）
        if (request.getCourseId() != null) {
            Course course = courseRepository.findById(request.getCourseId())
                    .orElseThrow(() -> new ResourceNotFoundException("课程不存在"));
            quiz.setCourse(course);
        }

        // 更新试卷信息
        quiz.setTitle(request.getTitle());
        quiz.setTotalPoints(request.getTotalPoints());

        // 保存更新
        Quiz updatedQuiz = quizRepository.save(quiz);

        return new QuizResponse(updatedQuiz);
    }

    /**
     * 删除试卷
     * 该功能用于组卷管理的试卷删除功能
     */
    public void deleteQuiz(Long quizId, Long teacherId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));

        // 验证权限：只能删除自己创建的试卷
        if (!quiz.getCreator().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限删除此试卷");
        }

        quizRepository.delete(quiz);
    }

    /**
     * 获取教师创建的所有试卷
     * 该功能用于组卷管理的试卷列表查看功能
     * @deprecated 使用 getAllQuizzesWithPublishStatus 替代，以获取发布状态
     */
    @Deprecated
    public List<QuizResponse> getQuizzesByTeacher(Long teacherId) {
        return getAllQuizzesWithPublishStatus(teacherId);
    }

    /**
     * 向试卷添加题目
     * 该功能用于组卷管理的题目添加功能
     */
    public void addQuestionToQuiz(Long quizId, QuizQuestionRequest request, Long teacherId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));

        // 验证权限：只能修改自己创建的试卷
        if (!quiz.getCreator().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限修改此试卷");
        }

        // 验证题目是否存在
        Question question = questionRepository.findById(request.getQuestionId())
                .orElseThrow(() -> new ResourceNotFoundException("题目不存在"));

        // 检查题目是否已经在试卷中
        boolean exists = quiz.getQuestions().stream()
                .anyMatch(q -> q.getId().equals(request.getQuestionId()));

        if (!exists) {
            // 如果题目不在试卷中，先添加到ManyToMany关系
            quiz.getQuestions().add(question);
            quizRepository.saveAndFlush(quiz); // 使用saveAndFlush确保立即保存
            System.out.println("[DEBUG] addQuestionToQuiz: 已保存ManyToMany关系, quizId=" + quizId + ", questionId=" + request.getQuestionId());
        } else {
            System.out.println("[DEBUG] addQuestionToQuiz: ManyToMany关系已存在, quizId=" + quizId + ", questionId=" + request.getQuestionId());
        }

        // 方法2：直接执行UPDATE（因为ManyToMany关系已经创建了记录）
        // 如果UPDATE影响的行数为0，则执行INSERT
        System.out.println("[DEBUG] addQuestionToQuiz: 准备插入/更新分数, quizId=" + quizId + 
                ", questionId=" + request.getQuestionId() + ", score=" + request.getScore() + 
                ", orderIndex=" + request.getOrderIndex());
        
        // 先尝试UPDATE（因为ManyToMany关系已经创建了记录）
        String updateSql = "UPDATE quiz_questions SET score = :score, order_index = :orderIndex " +
                "WHERE quiz_id = :quizId AND question_id = :questionId";
        int updateCount = entityManager.createNativeQuery(updateSql)
                .setParameter("quizId", quizId)
                .setParameter("questionId", request.getQuestionId())
                .setParameter("score", request.getScore())
                .setParameter("orderIndex", request.getOrderIndex())
                .executeUpdate();
        
        if (updateCount == 0) {
            // UPDATE没有影响任何行，说明记录不存在（理论上不应该发生，因为ManyToMany已经创建了记录）
            System.out.println("[DEBUG] addQuestionToQuiz: UPDATE影响0行，执行INSERT");
            String insertSql = "INSERT INTO quiz_questions (quiz_id, question_id, score, order_index) " +
                    "VALUES (:quizId, :questionId, :score, :orderIndex)";
            int insertCount = entityManager.createNativeQuery(insertSql)
                    .setParameter("quizId", quizId)
                    .setParameter("questionId", request.getQuestionId())
                    .setParameter("score", request.getScore())
                    .setParameter("orderIndex", request.getOrderIndex())
                    .executeUpdate();
            System.out.println("[DEBUG] addQuestionToQuiz: INSERT执行完成, insertCount=" + insertCount);
        } else {
            System.out.println("[DEBUG] addQuestionToQuiz: UPDATE执行完成, updateCount=" + updateCount);
        }
        
        // 刷新EntityManager确保更新立即生效
        entityManager.flush();
        
        // 验证分数是否已设置（使用原生SQL查询，绕过缓存）
        Integer savedScore = quizRepository.findScoreByQuizIdAndQuestionId(quizId, request.getQuestionId());
        System.out.println("[DEBUG] addQuestionToQuiz: 插入/更新后查询分数, quizId=" + quizId + 
                ", questionId=" + request.getQuestionId() + ", 期望分数=" + request.getScore() + 
                ", 实际分数=" + savedScore);
        
        // 如果分数不匹配，抛出异常
        if (savedScore == null || !savedScore.equals(request.getScore())) {
            throw new IllegalStateException("分数设置失败: 期望=" + request.getScore() + ", 实际=" + savedScore);
        }
    }

    /**
     * 从试卷移除题目
     * 该功能用于组卷管理的题目移除功能
     */
    public void removeQuestionFromQuiz(Long quizId, Long questionId, Long teacherId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));

        // 验证权限：只能修改自己创建的试卷
        if (!quiz.getCreator().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限修改此试卷");
        }

        // 从试卷中移除题目
        Question questionToRemove = quiz.getQuestions().stream()
                .filter(q -> q.getId().equals(questionId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("题目不在试卷中"));

        // 移除题目（这会自动删除quiz_questions表中的记录）
        quiz.getQuestions().remove(questionToRemove);
        quizRepository.save(quiz);
    }

    /**
     * 设置题目分数和顺序
     * 该功能用于组卷管理的题目设置功能
     */
    public void setQuestionSettings(Long quizId, QuizQuestionRequest request, Long teacherId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));

        // 验证权限：只能修改自己创建的试卷
        if (!quiz.getCreator().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限修改此试卷");
        }

        // 验证题目是否在试卷中
        boolean exists = quiz.getQuestions().stream()
                .anyMatch(q -> q.getId().equals(request.getQuestionId()));

        if (!exists) {
            throw new IllegalArgumentException("题目不在试卷中");
        }

        // 使用原生SQL更新分数和顺序
        quizRepository.updateQuestionScoreAndOrder(
                quizId,
                request.getQuestionId(),
                request.getScore(),
                request.getOrderIndex()
        );
    }

    /**
     * 复制试卷
     * 该功能用于组卷管理的试卷复制功能
     */
    public QuizResponse copyQuiz(Long quizId, String newTitle, Long teacherId) {
        Quiz originalQuiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));

        // 验证权限：只能复制自己创建的试卷
        if (!originalQuiz.getCreator().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限复制此试卷");
        }

        // 创建新试卷
        Quiz newQuiz = new Quiz();
        newQuiz.setTitle(newTitle);
        newQuiz.setCreator(originalQuiz.getCreator());
        newQuiz.setCourse(originalQuiz.getCourse());
        newQuiz.setTotalPoints(originalQuiz.getTotalPoints());
        
        // ✅ 修复：创建新的集合，避免共享引用
        // 不能直接使用 setQuestions(originalQuiz.getQuestions())，因为会共享集合引用
        // 先保存新试卷（不设置questions），然后再通过关联表添加题目
        Quiz savedQuiz = quizRepository.save(newQuiz);
        
        // 获取原试卷的题目列表（确保已加载）
        List<com.example.smartlearn.model.Question> originalQuestions = originalQuiz.getQuestions();
        if (originalQuestions == null) {
            originalQuestions = new java.util.ArrayList<>();
        }

        // 复制 quiz_questions 表的分数和顺序
        if (originalQuestions != null && !originalQuestions.isEmpty()) {
            int orderIndex = 1;
            for (com.example.smartlearn.model.Question question : originalQuestions) {
                try {
                    // 获取原试卷中该题目的分数和顺序
                    Integer originalScore = quizRepository.findScoreByQuizIdAndQuestionId(quizId, question.getId());
                    Integer originalOrder = quizRepository.findOrderIndexByQuizIdAndQuestionId(quizId, question.getId());
                    
                    // 设置到新试卷（如果原试卷没有设置，使用默认值）
                    Integer score = originalScore != null ? originalScore : 10; // 默认分数10
                    Integer order = originalOrder != null ? originalOrder : orderIndex; // 使用原顺序或递增顺序
                    
                    quizRepository.insertQuestionScoreAndOrder(
                        savedQuiz.getId(),
                        question.getId(),
                        score,
                        order,
                        score,
                        order
                    );
                    orderIndex++;
                } catch (Exception e) {
                    // 如果获取分数或顺序失败，使用默认值继续
                    System.err.println("复制题目 " + question.getId() + " 的分数和顺序时出错: " + e.getMessage());
                    quizRepository.insertQuestionScoreAndOrder(
                        savedQuiz.getId(),
                        question.getId(),
                        10, // 默认分数
                        orderIndex,
                        10,
                        orderIndex
                    );
                    orderIndex++;
                }
            }
        }

        // 重新加载试卷以获取最新数据
        Quiz finalQuiz = quizRepository.findById(savedQuiz.getId())
                .orElseThrow(() -> new ResourceNotFoundException("试卷复制失败"));

        return new QuizResponse(finalQuiz);
    }

    /**
     * 通过课程ID获取试卷列表（教师端）
     * 该功能用于教师端按课程查看试卷
     */
    public List<QuizResponse> getQuizzesByCourse(Long courseId) {
        List<Quiz> quizzes = quizRepository.findAllByCourseCourseId(courseId);
        return quizzes.stream().map(QuizResponse::new).collect(Collectors.toList());
    }

    /**
     * 搜索试卷（按ID或标题）
     * 该功能用于组卷管理的试卷搜索功能
     * @param teacherId 教师ID
     * @param keyword 搜索关键词（可以是ID或标题）
     * @return 匹配的试卷列表（包含发布状态）
     */
    public List<QuizResponse> searchQuizzes(Long teacherId, String keyword) {
        List<Quiz> quizzes;
        
        // 尝试将关键词解析为ID
        try {
            Long quizId = Long.parseLong(keyword);
            // 如果是数字，尝试按ID查找
            Quiz quiz = quizRepository.findById(quizId).orElse(null);
            if (quiz != null && quiz.getCreator().getTeacherId().equals(teacherId)) {
                quizzes = List.of(quiz);
            } else {
                // ID不存在或不属于该教师，按标题搜索
                quizzes = quizRepository.findByCreatorTeacherIdAndTitleContaining(teacherId, keyword);
            }
        } catch (NumberFormatException e) {
            // 不是数字，按标题搜索
            quizzes = quizRepository.findByCreatorTeacherIdAndTitleContaining(teacherId, keyword);
        }
        
        // 获取已发布的试卷ID集合
        List<com.example.smartlearn.model.Task> publishedTasks = taskRepository.findByType(com.example.smartlearn.model.Task.TaskType.QUIZ);
        java.util.Set<Long> publishedQuizIds = publishedTasks.stream()
                .filter(task -> task.getIsPublished() != null && task.getIsPublished() && task.getQuiz() != null)
                .map(task -> task.getQuiz().getId())
                .collect(java.util.stream.Collectors.toSet());
        
        // 为每个试卷设置发布状态
        return quizzes.stream()
                .map(quiz -> {
                    QuizResponse response = new QuizResponse(quiz);
                    response.setIsPublished(publishedQuizIds.contains(quiz.getId()));
                    return response;
                })
                .collect(Collectors.toList());
    }

    /**
     * 获取教师创建的所有试卷（包括已发布和未发布的）
     * 该功能用于组卷管理的试卷列表查看功能，显示发布状态
     * @param teacherId 教师ID
     * @return 试卷列表（包含发布状态信息）
     */
    public List<QuizResponse> getAllQuizzesWithPublishStatus(Long teacherId) {
        List<Quiz> quizzes = quizRepository.findByCreatorTeacherId(teacherId);
        
        // 获取所有已发布的试卷ID
        List<com.example.smartlearn.model.Task> publishedTasks = taskRepository.findByType(com.example.smartlearn.model.Task.TaskType.QUIZ);
        publishedTasks = publishedTasks.stream()
                .filter(task -> task.getIsPublished() != null && task.getIsPublished())
                .collect(Collectors.toList());
        
        java.util.Set<Long> publishedQuizIds = publishedTasks.stream()
                .filter(task -> task.getQuiz() != null)
                .map(task -> task.getQuiz().getId())
                .collect(java.util.stream.Collectors.toSet());
        
        // 为每个试卷设置发布状态
        return quizzes.stream()
                .map(quiz -> {
                    QuizResponse response = new QuizResponse(quiz);
                    response.setIsPublished(publishedQuizIds.contains(quiz.getId()));
                    return response;
                })
                .collect(Collectors.toList());
    }

    /**
     * 根据课程ID和教师ID获取试卷列表
     * 该功能用于组卷管理的按课程筛选试卷
     */
    public List<QuizResponse> getQuizzesByCourseAndTeacher(Long courseId, Long teacherId) {
        List<Quiz> quizzes = quizRepository.findByCreatorTeacherIdAndCourseCourseId(teacherId, courseId);
        
        // 获取已发布的试卷ID集合
        List<com.example.smartlearn.model.Task> publishedTasks = taskRepository.findByType(com.example.smartlearn.model.Task.TaskType.QUIZ);
        java.util.Set<Long> publishedQuizIds = publishedTasks.stream()
                .filter(task -> task.getIsPublished() != null && task.getIsPublished() && task.getQuiz() != null)
                .map(task -> task.getQuiz().getId())
                .collect(java.util.stream.Collectors.toSet());
        
        return quizzes.stream()
                .map(quiz -> {
                    QuizResponse response = new QuizResponse(quiz);
                    response.setIsPublished(publishedQuizIds.contains(quiz.getId()));
                    return response;
                })
                .collect(Collectors.toList());
    }

    /**
     * 检查试卷是否已发布
     * @param quizId 试卷ID
     * @return true表示已发布，false表示未发布
     */
    public boolean isQuizPublished(Long quizId) {
        List<com.example.smartlearn.model.Task> tasks = taskRepository.findByQuizIdAndIsPublished(quizId, true);
        return !tasks.isEmpty();
    }
}