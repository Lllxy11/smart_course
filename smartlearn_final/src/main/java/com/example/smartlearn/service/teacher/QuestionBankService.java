package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.QuestionFilterRequest;
import com.example.smartlearn.dto.request.QuestionRequest;
import com.example.smartlearn.dto.response.QuestionResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.QuestionVersion;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuestionVersionRepository;
import com.example.smartlearn.repository.QuizRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 该服务类用于题库管理的业务逻辑处理。
 * 包括题目的创建、查询、更新、删除等功能。
 */
@Service
@Transactional
public class QuestionBankService {

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private KnowledgePointRepository knowledgePointRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private QuestionVersionRepository questionVersionRepository;

    /**
     * 创建新题目
     * 该功能用于题库管理的题目创建功能
     */
    public QuestionResponse createQuestion(QuestionRequest request, Long teacherId) {
        // 验证课程是否存在且属于当前教师
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("课程不存在"));
        
        if (!course.getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限在此课程下创建题目");
        }

        // 验证知识点是否存在（如果提供了知识点ID）
        KnowledgePoint knowledgePoint = null;
        if (request.getKnowledgePointId() != null) {
            knowledgePoint = knowledgePointRepository.findById(request.getKnowledgePointId())
                    .orElseThrow(() -> new ResourceNotFoundException("知识点不存在"));
            
            if (!knowledgePoint.getCourse().getCourseId().equals(request.getCourseId())) {
                throw new IllegalArgumentException("知识点不属于指定课程");
            }
        }

        // 创建题目实体
        Question question = new Question();
        question.setCourse(course);
        question.setKnowledgePoint(knowledgePoint);
        question.setType(Question.QuestionType.valueOf(request.getType()));
        question.setBody(request.getBody());
        question.setDifficulty(request.getDifficulty());

        // 保存题目
        Question savedQuestion = questionRepository.save(question);
        
        return new QuestionResponse(savedQuestion);
    }

    /**
     * 根据条件筛选题目
     * 该功能用于题库管理的题目检索和筛选功能
     */
    public Page<QuestionResponse> getQuestions(QuestionFilterRequest request, Long teacherId) {
        // 创建分页对象
        Pageable pageable = PageRequest.of(request.getPage(), request.getSize());
        
        // 转换类型参数
        Question.QuestionType questionType = null;
        if (request.getType() != null && !request.getType().isEmpty()) {
            try {
                questionType = Question.QuestionType.valueOf(request.getType());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("无效的题目类型: " + request.getType());
            }
        }
        
        // 调用Repository的复杂条件查询
        Page<Question> questions = questionRepository.findByConditions(
                request.getCourseId(),
                request.getKnowledgePointId(),
                questionType,
                request.getDifficulty(),
                request.getKeyword(),
                pageable
        );
        
        // 转换为响应对象
        Page<QuestionResponse> responses = questions.map(QuestionResponse::new);
        
        return responses;
    }

    /**
     * 根据ID获取题目详情
     * 该功能用于题库管理的题目详情查看功能
     */
    public QuestionResponse getQuestionById(Long questionId, Long teacherId) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("题目不存在"));
        
        // 验证权限：只能查看自己课程下的题目
        if (!question.getCourse().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限查看此题目");
        }
        
        return new QuestionResponse(question);
    }

    /**
     * 更新题目
     * 该功能用于题库管理的题目编辑功能
     */
    public QuestionResponse updateQuestion(Long questionId, QuestionRequest request, Long teacherId) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("题目不存在"));
        
        // 验证权限：只能修改自己课程下的题目
        if (!question.getCourse().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限修改此题目");
        }

        // 验证课程是否存在且属于当前教师
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("课程不存在"));
        
        if (!course.getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限在此课程下修改题目");
        }

        // 验证知识点是否存在（如果提供了知识点ID）
        KnowledgePoint knowledgePoint = null;
        if (request.getKnowledgePointId() != null) {
            knowledgePoint = knowledgePointRepository.findById(request.getKnowledgePointId())
                    .orElseThrow(() -> new ResourceNotFoundException("知识点不存在"));
            
            if (!knowledgePoint.getCourse().getCourseId().equals(request.getCourseId())) {
                throw new IllegalArgumentException("知识点不属于指定课程");
            }
        }

        // 保存当前版本到版本历史
        saveQuestionVersion(question, teacherId, "题目更新");

        // 更新题目信息
        question.setCourse(course);
        question.setKnowledgePoint(knowledgePoint);
        question.setType(Question.QuestionType.valueOf(request.getType()));
        question.setBody(request.getBody());
        question.setDifficulty(request.getDifficulty());

        // 保存更新
        Question updatedQuestion = questionRepository.save(question);
        
        return new QuestionResponse(updatedQuestion);
    }

    /**
     * 删除题目
     * 该功能用于题库管理的题目删除功能
     */
    public void deleteQuestion(Long questionId, Long teacherId) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("题目不存在"));

        // 验证权限：只能删除自己课程下的题目
        if (!question.getCourse().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限删除此题目");
        }

        // 检查题目是否被试卷使用
        Long quizCount = quizRepository.countQuizzesByQuestionId(questionId);
        if (quizCount != null && quizCount > 0) {
            List<Long> quizIds = quizRepository.findQuizIdsByQuestionId(questionId);
            throw new IllegalArgumentException(
                    String.format("该题目正在被 %d 张试卷使用，无法删除。涉及的试卷ID: %s", 
                            quizCount, quizIds.toString()));
        }
        
        questionRepository.delete(question);
    }

    /**
     * 批量删除题目
     * 该功能用于题库管理的批量删除功能
     */
    public void deleteQuestions(List<Long> questionIds, Long teacherId) {
        List<Question> questions = questionRepository.findAllById(questionIds);
        
        // 验证权限：只能删除自己课程下的题目
        for (Question question : questions) {
            if (!question.getCourse().getTeacherId().equals(teacherId)) {
                throw new IllegalArgumentException("您没有权限删除题目ID: " + question.getId());
            }
        }
        
        // 检查每个题目是否被试卷使用
        for (Question question : questions) {
            Long quizCount = quizRepository.countQuizzesByQuestionId(question.getId());
            if (quizCount != null && quizCount > 0) {
                List<Long> quizIds = quizRepository.findQuizIdsByQuestionId(question.getId());
                throw new IllegalArgumentException(
                        String.format("题目ID %d 正在被 %d 张试卷使用，无法删除。涉及的试卷ID: %s", 
                                question.getId(), quizCount, quizIds.toString()));
            }
        }
        
        questionRepository.deleteAll(questions);
    }

    /**
     * 根据课程ID获取题目列表
     * 该功能用于题库管理的按课程筛选功能
     */
    public List<QuestionResponse> getQuestionsByCourse(Long courseId, Long teacherId) {
        // 验证课程是否存在且属于当前教师
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("课程不存在"));
        
        if (!course.getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限查看此课程的题目");
        }
        
        List<Question> questions = questionRepository.findByCourseCourseId(courseId);
        
        return questions.stream()
                .map(QuestionResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * 根据关键词搜索题目
     * 该功能用于题库管理的关键词搜索功能
     */
    public List<QuestionResponse> searchQuestionsByKeyword(String keyword, Long teacherId) {
        List<Question> questions = questionRepository.findByKeyword(keyword);
        
        // 过滤出属于当前教师的题目
        List<Question> filteredQuestions = questions.stream()
                .filter(question -> question.getCourse().getTeacherId().equals(teacherId))
                .collect(Collectors.toList());
        
        return filteredQuestions.stream()
                .map(QuestionResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * 根据知识点ID获取题目列表
     * 该功能用于题库管理的按知识点筛选功能
     */
    public List<QuestionResponse> getQuestionsByKnowledgePoint(Long knowledgePointId, Long teacherId) {
        // 验证知识点是否存在
        KnowledgePoint knowledgePoint = knowledgePointRepository.findById(knowledgePointId)
                .orElseThrow(() -> new ResourceNotFoundException("知识点不存在"));
        
        // 验证权限：只能查看自己课程下的知识点
        if (!knowledgePoint.getCourse().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限查看此知识点的题目");
        }
        
        // 使用现有的多条件查询方法
        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE);
        Page<Question> questions = questionRepository.findByConditions(
                knowledgePoint.getCourse().getCourseId(),
                knowledgePointId,
                null, // 不限制题型
                null, // 不限制难度
                null, // 不限制关键词
                pageable
        );
        
        return questions.getContent().stream()
                .map(QuestionResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * 根据题型获取题目列表
     * 该功能用于题库管理的按题型筛选功能
     */
    public List<QuestionResponse> getQuestionsByType(String type, Long teacherId) {
        Question.QuestionType questionType;
        try {
            questionType = Question.QuestionType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("无效的题目类型: " + type);
        }
        
        // 使用现有的多条件查询方法
        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE);
        Page<Question> questions = questionRepository.findByConditions(
                null, // 不限制课程
                null, // 不限制知识点
                questionType,
                null, // 不限制难度
                null, // 不限制关键词
                pageable
        );
        
        // 过滤出属于当前教师的题目
        return questions.getContent().stream()
                .filter(question -> question.getCourse().getTeacherId().equals(teacherId))
                .map(QuestionResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * 根据难度获取题目列表
     * 该功能用于题库管理的按难度筛选功能
     */
    public List<QuestionResponse> getQuestionsByDifficulty(Integer difficulty, Long teacherId) {
        if (difficulty == null || difficulty < 1 || difficulty > 5) {
            throw new IllegalArgumentException("难度值必须在1-5之间");
        }
        
        // 使用现有的多条件查询方法
        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE);
        Page<Question> questions = questionRepository.findByConditions(
                null, // 不限制课程
                null, // 不限制知识点
                null, // 不限制题型
                difficulty,
                null, // 不限制关键词
                pageable
        );
        
        // 过滤出属于当前教师的题目
        return questions.getContent().stream()
                .filter(question -> question.getCourse().getTeacherId().equals(teacherId))
                .map(QuestionResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * 根据课程ID和知识点ID获取题目列表
     * 该功能用于题库管理的按课程和知识点组合筛选功能
     */
    public List<QuestionResponse> getQuestionsByCourseAndKnowledgePoint(Long courseId, Long knowledgePointId, Long teacherId) {
        // 验证课程是否存在且属于当前教师
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("课程不存在"));
        
        if (!course.getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限查看此课程的题目");
        }
        
        // 如果提供了知识点ID，验证知识点是否属于该课程
        if (knowledgePointId != null) {
            KnowledgePoint knowledgePoint = knowledgePointRepository.findById(knowledgePointId)
                    .orElseThrow(() -> new ResourceNotFoundException("知识点不存在"));
            
            if (!knowledgePoint.getCourse().getCourseId().equals(courseId)) {
                throw new IllegalArgumentException("知识点不属于指定课程");
            }
        }
        
        // 使用现有的多条件查询方法
        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE);
        Page<Question> questions = questionRepository.findByConditions(
                courseId,
                knowledgePointId,
                null, // 不限制题型
                null, // 不限制难度
                null, // 不限制关键词
                pageable
        );
        
        return questions.getContent().stream()
                .map(QuestionResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * 保存题目版本
     * 在更新题目前调用，保存当前版本到历史记录
     */
    private void saveQuestionVersion(Question question, Long teacherId, String changeDescription) {
        // 获取当前最大版本号
        Integer maxVersion = questionVersionRepository.findMaxVersionNumberByQuestionId(question.getId());
        int nextVersion = (maxVersion == null ? 0 : maxVersion) + 1;

        // 创建版本记录
        QuestionVersion version = new QuestionVersion();
        version.setQuestion(question);
        version.setVersionNumber(nextVersion);
        version.setBody(question.getBody());
        version.setDifficulty(question.getDifficulty());
        version.setKnowledgePoint(question.getKnowledgePoint());
        version.setType(question.getType());
        version.setModifiedBy(teacherId);
        version.setChangeDescription(changeDescription);

        questionVersionRepository.save(version);
    }

    /**
     * 获取题目的版本历史
     */
    public List<QuestionVersionResponse> getQuestionVersions(Long questionId, Long teacherId) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("题目不存在"));

        // 验证权限
        if (!question.getCourse().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限查看此题目的版本历史");
        }

        List<QuestionVersion> versions = questionVersionRepository
                .findByQuestionIdOrderByVersionNumberDesc(questionId);

        return versions.stream()
                .map(QuestionVersionResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * 题目版本响应DTO
     */
    public static class QuestionVersionResponse {
        private Long id;
        private Integer versionNumber;
        private String body;
        private Integer difficulty;
        private Long knowledgePointId;
        private String type;
        private Long modifiedBy;
        private java.time.LocalDateTime modifiedAt;
        private String changeDescription;

        public QuestionVersionResponse(QuestionVersion version) {
            this.id = version.getId();
            this.versionNumber = version.getVersionNumber();
            this.body = version.getBody();
            this.difficulty = version.getDifficulty();
            this.knowledgePointId = version.getKnowledgePoint() != null ? 
                    version.getKnowledgePoint().getId() : null;
            this.type = version.getType() != null ? version.getType().name() : null;
            this.modifiedBy = version.getModifiedBy();
            this.modifiedAt = version.getModifiedAt();
            this.changeDescription = version.getChangeDescription();
        }

        // Getters and Setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Integer getVersionNumber() { return versionNumber; }
        public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }
        public String getBody() { return body; }
        public void setBody(String body) { this.body = body; }
        public Integer getDifficulty() { return difficulty; }
        public void setDifficulty(Integer difficulty) { this.difficulty = difficulty; }
        public Long getKnowledgePointId() { return knowledgePointId; }
        public void setKnowledgePointId(Long knowledgePointId) { this.knowledgePointId = knowledgePointId; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public Long getModifiedBy() { return modifiedBy; }
        public void setModifiedBy(Long modifiedBy) { this.modifiedBy = modifiedBy; }
        public java.time.LocalDateTime getModifiedAt() { return modifiedAt; }
        public void setModifiedAt(java.time.LocalDateTime modifiedAt) { this.modifiedAt = modifiedAt; }
        public String getChangeDescription() { return changeDescription; }
        public void setChangeDescription(String changeDescription) { this.changeDescription = changeDescription; }
    }
}
