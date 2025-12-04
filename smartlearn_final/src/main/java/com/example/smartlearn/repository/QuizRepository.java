package com.example.smartlearn.repository;

import com.example.smartlearn.model.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 该Repository接口用于试卷数据访问功能。
 * 提供试卷的基本CRUD操作。
 */
@Repository
public interface QuizRepository extends JpaRepository<Quiz, Long> {

    /**
     * 根据创建者ID查找试卷列表
     * 该功能用于组卷管理的按教师筛选试卷
     */
    List<Quiz> findByCreatorTeacherId(Long teacherId);

    /**
     * 根据标题模糊查询试卷
     * 该功能用于组卷管理的试卷标题搜索
     */
    List<Quiz> findByTitleContaining(String title);

    /**
     * 根据创建者ID和标题模糊查询试卷
     * 该功能用于组卷管理的按教师和标题搜索试卷
     */
    List<Quiz> findByCreatorTeacherIdAndTitleContaining(Long teacherId, String title);

    /**
     * 根据创建者ID和课程ID查询试卷
     * 该功能用于组卷管理的按教师和课程筛选试卷
     */
    List<Quiz> findByCreatorTeacherIdAndCourseCourseId(Long teacherId, Long courseId);

    /**
     * 根据课程ID查找试卷列表
     * 该功能用于按课程筛选试卷
     */
    List<Quiz> findAllByCourseCourseId(Long courseId);

    /**
     * 更新quiz_questions表中的分数和顺序
     * 该方法用于在添加题目后设置分数和顺序信息
     * 由于ManyToMany关系已经创建了记录，这里使用UPDATE更新
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query(value = "UPDATE quiz_questions SET score = :score, order_index = :orderIndex " +
            "WHERE quiz_id = :quizId AND question_id = :questionId", nativeQuery = true)
    int updateQuestionScoreAndOrder(@Param("quizId") Long quizId,
                                     @Param("questionId") Long questionId,
                                     @Param("score") Integer score,
                                     @Param("orderIndex") Integer orderIndex);

    /**
     * 查询quiz_questions表中的分数
     * 该方法用于获取题目在试卷中的分数
     * 使用原生SQL查询，确保绕过缓存获取最新数据
     */
    @Query(value = "SELECT score FROM quiz_questions " +
            "WHERE quiz_id = :quizId AND question_id = :questionId", nativeQuery = true)
    Integer findScoreByQuizIdAndQuestionId(
            @Param("quizId") Long quizId,
            @Param("questionId") Long questionId);
    
    /**
     * 查询quiz_questions表中的所有分数（用于调试）
     */
    @Query(value = "SELECT question_id, score FROM quiz_questions " +
            "WHERE quiz_id = :quizId ORDER BY order_index", nativeQuery = true)
    List<Object[]> findAllScoresByQuizId(@Param("quizId") Long quizId);

    /**
     * 查询quiz_questions表中的顺序
     * 该方法用于获取题目在试卷中的顺序
     */
    @Query(value = "SELECT order_index FROM quiz_questions " +
            "WHERE quiz_id = :quizId AND question_id = :questionId", nativeQuery = true)
    Integer findOrderIndexByQuizIdAndQuestionId(
            @Param("quizId") Long quizId,
            @Param("questionId") Long questionId);

    /**
     * 插入quiz_questions表中的分数和顺序
     * 如果记录已存在，则使用ON DUPLICATE KEY UPDATE更新
     * 注意：在ON DUPLICATE KEY UPDATE中，需要重新绑定参数
     * 使用flushAutomatically确保立即执行，但不清除缓存（避免查询不到数据）
     */
    @Modifying(clearAutomatically = false, flushAutomatically = true)
    @Transactional
    @Query(value = "INSERT INTO quiz_questions (quiz_id, question_id, score, order_index) " +
            "VALUES (:quizId, :questionId, :score, :orderIndex) " +
            "ON DUPLICATE KEY UPDATE score = :score2, order_index = :orderIndex2", nativeQuery = true)
    void insertQuestionScoreAndOrder(@Param("quizId") Long quizId,
                                     @Param("questionId") Long questionId,
                                     @Param("score") Integer score,
                                     @Param("orderIndex") Integer orderIndex,
                                     @Param("score2") Integer score2,
                                     @Param("orderIndex2") Integer orderIndex2);

    /**
     * 使用JOIN FETCH加载Quiz及其creator，避免懒加载问题
     */
    @Query("SELECT q FROM Quiz q LEFT JOIN FETCH q.creator WHERE q.id = :quizId")
    java.util.Optional<Quiz> findByIdWithCreator(@Param("quizId") Long quizId);

    /**
     * 查询题目被哪些试卷使用
     * 返回包含该题目的所有试卷ID列表
     */
    @Query(value = "SELECT DISTINCT quiz_id FROM quiz_questions WHERE question_id = :questionId", nativeQuery = true)
    List<Long> findQuizIdsByQuestionId(@Param("questionId") Long questionId);

    /**
     * 统计题目被多少张试卷使用
     */
    @Query(value = "SELECT COUNT(DISTINCT quiz_id) FROM quiz_questions WHERE question_id = :questionId", nativeQuery = true)
    Long countQuizzesByQuestionId(@Param("questionId") Long questionId);
} 