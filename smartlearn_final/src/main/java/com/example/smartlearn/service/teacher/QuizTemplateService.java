package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.QuizTemplateRequest;
import com.example.smartlearn.dto.response.QuizTemplateResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.QuizTemplate;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.QuizTemplateRepository;
import com.example.smartlearn.repository.TeacherRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 组卷模板服务
 * 提供组卷模板的保存、查询、应用等功能
 */
@Service
@Transactional
public class QuizTemplateService {

    @Autowired
    private QuizTemplateRepository quizTemplateRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private QuizAdvancedService quizAdvancedService;

    /**
     * 保存组卷模板
     */
    public QuizTemplateResponse saveTemplate(QuizTemplateRequest request, Long teacherId) {
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("教师不存在"));

        Course course = null;
        if (request.getCourseId() != null) {
            course = courseRepository.findById(request.getCourseId())
                    .orElseThrow(() -> new ResourceNotFoundException("课程不存在"));
            if (!course.getTeacherId().equals(teacherId)) {
                throw new IllegalArgumentException("您没有权限在此课程下创建模板");
            }
        }

        QuizTemplate template = new QuizTemplate();
        template.setName(request.getName());
        template.setDescription(request.getDescription());
        template.setTeacher(teacher);
        template.setCourse(course);

        // 将组卷参数序列化为JSON
        try {
            Map<String, Object> config = new HashMap<>();
            config.put("knowledgePointIds", request.getKnowledgePointIds());
            config.put("typeList", request.getTypeList());
            config.put("minDifficulty", request.getMinDifficulty());
            config.put("maxDifficulty", request.getMaxDifficulty());
            config.put("totalQuestions", request.getTotalQuestions());
            config.put("totalPoints", request.getTotalPoints());
            config.put("enableDeduplication", request.getEnableDeduplication());
            config.put("similarityThreshold", request.getSimilarityThreshold());
            template.setTemplateConfig(objectMapper.writeValueAsString(config));
        } catch (Exception e) {
            throw new RuntimeException("保存模板配置失败: " + e.getMessage(), e);
        }

        QuizTemplate saved = quizTemplateRepository.save(template);
        return new QuizTemplateResponse(saved);
    }

    /**
     * 应用模板组卷
     */
    public com.example.smartlearn.dto.response.QuizResponse applyTemplate(
            Long templateId, Long teacherId, String quizTitle) {
        QuizTemplate template = quizTemplateRepository.findById(templateId)
                .orElseThrow(() -> new ResourceNotFoundException("模板不存在"));

        // 验证权限
        if (!template.getTeacher().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限使用此模板");
        }

        // 解析模板配置
        try {
            Map<String, Object> config = objectMapper.readValue(
                    template.getTemplateConfig(),
                    new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {}
            );

            // 构建组卷请求
            com.example.smartlearn.dto.request.QuizAdvancedRequest.AutoGenerateQuizRequest request =
                    new com.example.smartlearn.dto.request.QuizAdvancedRequest.AutoGenerateQuizRequest();
            request.courseId = template.getCourse() != null ? template.getCourse().getCourseId() : null;
            List<?> knowledgePointIdsRaw = (List<?>) config.get("knowledgePointIds");
            if (knowledgePointIdsRaw != null) {
                request.knowledgePointIds = knowledgePointIdsRaw.stream()
                        .map(id -> id instanceof Long ? (Long) id : ((Number) id).longValue())
                        .collect(java.util.stream.Collectors.toList());
            } else {
                request.knowledgePointIds = null;
            }
            
            @SuppressWarnings("unchecked")
            List<String> typeList = (List<String>) config.get("typeList");
            request.typeList = typeList;
            request.minDifficulty = config.get("minDifficulty") != null ?
                    ((Number) config.get("minDifficulty")).intValue() : null;
            request.maxDifficulty = config.get("maxDifficulty") != null ?
                    ((Number) config.get("maxDifficulty")).intValue() : null;
            request.totalQuestions = ((Number) config.get("totalQuestions")).intValue();
            request.totalPoints = ((Number) config.get("totalPoints")).intValue();
            request.quizTitle = quizTitle != null ? quizTitle : template.getName() + " - " + java.time.LocalDateTime.now();
            request.enableDeduplication = config.get("enableDeduplication") != null ?
                    (Boolean) config.get("enableDeduplication") : true;
            request.similarityThreshold = config.get("similarityThreshold") != null ?
                    ((Number) config.get("similarityThreshold")).doubleValue() : 0.7;

            // 执行组卷
            com.example.smartlearn.dto.response.QuizResponse response = 
                    quizAdvancedService.autoGenerateQuiz(request, teacherId);

            // 更新模板使用次数
            template.setUsageCount(template.getUsageCount() + 1);
            quizTemplateRepository.save(template);

            return response;
        } catch (Exception e) {
            throw new RuntimeException("应用模板失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取教师的模板列表
     */
    @Transactional(readOnly = true)
    public List<QuizTemplateResponse> getTemplates(Long teacherId, Long courseId) {
        List<QuizTemplate> templates;
        if (courseId != null) {
            templates = quizTemplateRepository.findByTeacherTeacherIdAndCourseCourseIdOrderByUpdatedAtDesc(
                    teacherId, courseId);
        } else {
            templates = quizTemplateRepository.findByTeacherTeacherIdOrderByUpdatedAtDesc(teacherId);
        }
        return templates.stream()
                .map(QuizTemplateResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * 获取热门模板
     */
    @Transactional(readOnly = true)
    public List<QuizTemplateResponse> getPopularTemplates(Long teacherId) {
        List<QuizTemplate> templates = quizTemplateRepository.findPopularTemplatesByTeacherId(teacherId);
        return templates.stream()
                .map(QuizTemplateResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * 删除模板
     */
    public void deleteTemplate(Long templateId, Long teacherId) {
        QuizTemplate template = quizTemplateRepository.findById(templateId)
                .orElseThrow(() -> new ResourceNotFoundException("模板不存在"));

        if (!template.getTeacher().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限删除此模板");
        }

        quizTemplateRepository.delete(template);
    }
}

