package com.example.smartlearn.service;

import com.example.smartlearn.model.Question;
import com.example.smartlearn.repository.QuestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QuestionService {
    
    private final QuestionRepository questionRepository;
    
    // 创建题目
    public Question createQuestion(Question question) {
        return questionRepository.save(question);
    }
    
    // 根据ID获取题目
    public Question getQuestionById(Integer id) {
        return questionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("题目不存在"));
    }
    
    // 更新题目
    public Question updateQuestion(Integer id, Question questionDetails) {
        Question question = getQuestionById(id);
        question.setCourseId(questionDetails.getCourseId());
        question.setKnowledgePointId(questionDetails.getKnowledgePointId());
        question.setType(questionDetails.getType());
        question.setBody(questionDetails.getBody());
        question.setDifficulty(questionDetails.getDifficulty());
        return questionRepository.save(question);
    }
    
    // 删除题目
    public void deleteQuestion(Integer id) {
        questionRepository.deleteById(id);
    }
    
    // 批量删除题目
    public void batchDeleteQuestions(List<Integer> ids) {
        questionRepository.deleteAllById(ids);
    }
    
    // 分页搜索题目
    public Map<String, Object> searchQuestions(Integer teacherId, Integer courseId, Question.QuestionType type, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Question> questionPage;
        
        if (courseId != null && type != null) {
            questionPage = questionRepository.findByTeacherIdAndCourseIdAndType(teacherId, courseId, type, pageable);
        } else if (courseId != null) {
            questionPage = questionRepository.findByTeacherIdAndCourseId(teacherId, courseId, pageable);
        } else if (type != null) {
            questionPage = questionRepository.findByTeacherIdAndType(teacherId, type, pageable);
        } else {
            questionPage = questionRepository.findByTeacherId(teacherId, pageable);
        }
        
        // 为每个题目添加courseName和knowledgePointName字段
        List<Map<String, Object>> enrichedQuestions = questionPage.getContent().stream()
                .map(this::enrichQuestionData)
                .toList();
        
        Map<String, Object> result = new HashMap<>();
        result.put("content", enrichedQuestions);
        result.put("totalPages", questionPage.getTotalPages());
        result.put("totalElements", questionPage.getTotalElements());
        result.put("currentPage", page);
        result.put("size", size);
        
        return result;
    }
    
    // 根据课程获取题目
    public List<Map<String, Object>> getQuestionsByCourse(Integer teacherId, Integer courseId) {
        List<Question> questions = questionRepository.findByTeacherIdAndCourseId(teacherId, courseId);
        return questions.stream()
                .map(this::enrichQuestionData)
                .toList();
    }
    
    // 关键词搜索题目
    public List<Map<String, Object>> searchByKeyword(Integer teacherId, String keyword) {
        List<Question> questions = questionRepository.findByTeacherIdAndBodyContaining(teacherId, keyword);
        return questions.stream()
                .map(this::enrichQuestionData)
                .toList();
    }
    
    // 关键词搜索题目（指定课程）
    public List<Map<String, Object>> searchByKeywordAndCourse(Integer teacherId, Integer courseId, String keyword) {
        List<Question> questions = questionRepository.findByTeacherIdAndCourseIdAndBodyContaining(teacherId, courseId, keyword);
        return questions.stream()
                .map(this::enrichQuestionData)
                .toList();
    }
    
    // 关键词搜索题目（指定类型）
    public List<Map<String, Object>> searchByKeywordAndType(Integer teacherId, Question.QuestionType type, String keyword) {
        List<Question> questions = questionRepository.findByTeacherIdAndTypeAndBodyContaining(teacherId, type, keyword);
        return questions.stream()
                .map(this::enrichQuestionData)
                .toList();
    }
    
    // 关键词搜索题目（指定课程和类型）
    public List<Map<String, Object>> searchByKeywordAndCourseAndType(Integer teacherId, Integer courseId, Question.QuestionType type, String keyword) {
        List<Question> questions = questionRepository.findByTeacherIdAndCourseIdAndTypeAndBodyContaining(teacherId, courseId, type, keyword);
        return questions.stream()
                .map(this::enrichQuestionData)
                .toList();
    }
    
    // 为题目数据添加courseName和knowledgePointName字段
    private Map<String, Object> enrichQuestionData(Question question) {
        Map<String, Object> enrichedData = new HashMap<>();
        enrichedData.put("id", question.getId());
        enrichedData.put("courseId", question.getCourseId());
        enrichedData.put("type", question.getType());
        enrichedData.put("body", question.getBody());
        enrichedData.put("difficulty", question.getDifficulty());
        enrichedData.put("knowledgePointId", question.getKnowledgePointId());
        enrichedData.put("createdAt", question.getCreatedAt());
        enrichedData.put("updatedAt", question.getUpdatedAt());
        
        // 添加默认的courseName和knowledgePointName
        enrichedData.put("courseName", "课程" + question.getCourseId());
        enrichedData.put("knowledgePointName", "知识点" + question.getKnowledgePointId());
        
        return enrichedData;
    }
} 