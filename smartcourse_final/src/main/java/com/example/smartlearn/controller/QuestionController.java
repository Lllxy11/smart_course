package com.example.smartlearn.controller;

import com.example.smartlearn.model.Question;
import com.example.smartlearn.service.QuestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/teacher/question-bank-v2")
@RequiredArgsConstructor
public class QuestionController {
    
    private final QuestionService questionService;
    
    // 创建题目
    @PostMapping("/create")
    public ResponseEntity<Question> createQuestion(@RequestBody Map<String, Object> request) {
        Question question = new Question();
        question.setTeacherId((Integer) request.get("teacherId"));
        question.setCourseId((Integer) request.get("courseId"));
        question.setKnowledgePointId((Integer) request.get("knowledgePointId"));
        question.setType(Question.QuestionType.valueOf((String) request.get("type")));
        question.setBody((String) request.get("body"));
        question.setDifficulty((Integer) request.get("difficulty"));
        
        Question createdQuestion = questionService.createQuestion(question);
        return ResponseEntity.ok(createdQuestion);
    }
    
    // 搜索题目（分页）
    @PostMapping("/search")
    public ResponseEntity<Map<String, Object>> searchQuestions(@RequestBody Map<String, Object> request) {
        Integer teacherId = (Integer) request.get("teacherId");
        Map<String, Object> data = (Map<String, Object>) request.get("data");
        
        Integer courseId = data.get("courseId") != null ? (Integer) data.get("courseId") : null;
        String typeStr = (String) data.get("type");
        Question.QuestionType type = typeStr != null ? Question.QuestionType.valueOf(typeStr) : null;
        Integer page = (Integer) data.get("page");
        Integer size = (Integer) data.get("size");
        
        Map<String, Object> result = questionService.searchQuestions(teacherId, courseId, type, page, size);
        return ResponseEntity.ok(result);
    }
    
    // 获取题目详情
    @PostMapping("/detail")
    public ResponseEntity<Question> getQuestionDetail(@RequestBody Map<String, Object> request) {
        Integer id = (Integer) request.get("id");
        Question question = questionService.getQuestionById(id);
        return ResponseEntity.ok(question);
    }
    
    // 更新题目
    @PostMapping("/update")
    public ResponseEntity<Question> updateQuestion(@RequestBody Map<String, Object> request) {
        Integer id = (Integer) request.get("id");
        Map<String, Object> data = (Map<String, Object>) request.get("data");
        
        Question questionDetails = new Question();
        questionDetails.setCourseId((Integer) data.get("courseId"));
        questionDetails.setKnowledgePointId((Integer) data.get("knowledgePointId"));
        questionDetails.setType(Question.QuestionType.valueOf((String) data.get("type")));
        questionDetails.setBody((String) data.get("body"));
        questionDetails.setDifficulty((Integer) data.get("difficulty"));
        
        Question updatedQuestion = questionService.updateQuestion(id, questionDetails);
        return ResponseEntity.ok(updatedQuestion);
    }
    
    // 删除题目
    @PostMapping("/delete")
    public ResponseEntity<Void> deleteQuestion(@RequestBody Map<String, Object> request) {
        Integer id = (Integer) request.get("id");
        questionService.deleteQuestion(id);
        return ResponseEntity.ok().build();
    }
    
    // 批量删除题目
    @PostMapping("/batch-delete")
    public ResponseEntity<Void> batchDeleteQuestions(@RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<Integer> ids = (List<Integer>) request.get("ids");
        questionService.batchDeleteQuestions(ids);
        return ResponseEntity.ok().build();
    }
    
    // 根据课程获取题目
    @PostMapping("/by-course")
    public ResponseEntity<List<Map<String, Object>>> getQuestionsByCourse(@RequestBody Map<String, Object> request) {
        Integer teacherId = (Integer) request.get("teacherId");
        Integer courseId = (Integer) request.get("courseId");
        List<Map<String, Object>> questions = questionService.getQuestionsByCourse(teacherId, courseId);
        return ResponseEntity.ok(questions);
    }
    
    // 关键词搜索题目
    @PostMapping("/search-by-keyword")
    public ResponseEntity<Map<String, Object>> searchByKeyword(@RequestBody Map<String, Object> request) {
        Integer teacherId = (Integer) request.get("teacherId");
        String keyword = (String) request.get("keyword");
        
        List<Map<String, Object>> questions = questionService.searchByKeyword(teacherId, keyword);
        
        Map<String, Object> result = new HashMap<>();
        result.put("content", questions);
        
        return ResponseEntity.ok(result);
    }
} 