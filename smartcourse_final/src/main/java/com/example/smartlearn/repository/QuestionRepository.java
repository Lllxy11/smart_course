package com.example.smartlearn.repository;

import com.example.smartlearn.model.Question;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Integer> {
    
    // 根据教师ID查找题目
    List<Question> findByTeacherId(Integer teacherId);
    
    // 根据课程ID查找题目
    List<Question> findByCourseId(Integer courseId);
    
    // 根据教师ID和课程ID查找题目
    List<Question> findByTeacherIdAndCourseId(Integer teacherId, Integer courseId);
    
    // 根据教师ID和题目类型查找题目
    List<Question> findByTeacherIdAndType(Integer teacherId, Question.QuestionType type);
    
    // 根据课程ID和题目类型查找题目
    List<Question> findByCourseIdAndType(Integer courseId, Question.QuestionType type);
    
    // 根据教师ID、课程ID和题目类型查找题目
    List<Question> findByTeacherIdAndCourseIdAndType(Integer teacherId, Integer courseId, Question.QuestionType type);
    
    // 根据教师ID分页查找题目
    Page<Question> findByTeacherId(Integer teacherId, Pageable pageable);
    
    // 根据教师ID和课程ID分页查找题目
    Page<Question> findByTeacherIdAndCourseId(Integer teacherId, Integer courseId, Pageable pageable);
    
    // 根据教师ID和题目类型分页查找题目
    Page<Question> findByTeacherIdAndType(Integer teacherId, Question.QuestionType type, Pageable pageable);
    
    // 根据教师ID、课程ID和题目类型分页查找题目
    Page<Question> findByTeacherIdAndCourseIdAndType(Integer teacherId, Integer courseId, Question.QuestionType type, Pageable pageable);
    
    // 关键词搜索 - 在题目内容中搜索
    @Query("SELECT q FROM Question q WHERE q.teacherId = :teacherId AND q.body LIKE %:keyword%")
    List<Question> findByTeacherIdAndBodyContaining(@Param("teacherId") Integer teacherId, @Param("keyword") String keyword);
    
    // 关键词搜索 - 在题目内容中搜索（指定课程）
    @Query("SELECT q FROM Question q WHERE q.teacherId = :teacherId AND q.courseId = :courseId AND q.body LIKE %:keyword%")
    List<Question> findByTeacherIdAndCourseIdAndBodyContaining(@Param("teacherId") Integer teacherId, @Param("courseId") Integer courseId, @Param("keyword") String keyword);
    
    // 关键词搜索 - 在题目内容中搜索（指定类型）
    @Query("SELECT q FROM Question q WHERE q.teacherId = :teacherId AND q.type = :type AND q.body LIKE %:keyword%")
    List<Question> findByTeacherIdAndTypeAndBodyContaining(@Param("teacherId") Integer teacherId, @Param("type") Question.QuestionType type, @Param("keyword") String keyword);
    
    // 关键词搜索 - 在题目内容中搜索（指定课程和类型）
    @Query("SELECT q FROM Question q WHERE q.teacherId = :teacherId AND q.courseId = :courseId AND q.type = :type AND q.body LIKE %:keyword%")
    List<Question> findByTeacherIdAndCourseIdAndTypeAndBodyContaining(@Param("teacherId") Integer teacherId, @Param("courseId") Integer courseId, @Param("type") Question.QuestionType type, @Param("keyword") String keyword);
} 