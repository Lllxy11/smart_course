package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.response.TaskAiScoreResultResponse;
import com.example.smartlearn.model.AiGradingResult;
import com.example.smartlearn.model.Student;
import com.example.smartlearn.model.StudentAnswer;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.StudentCourse;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.StudentAnswerRepository;
import com.example.smartlearn.repository.AiGradingResultRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.math.BigDecimal;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;


@Service
public class ReportAiScoreService {
    private static final Logger logger = LoggerFactory.getLogger(ReportAiScoreService.class);

    /**
     * 兼容前端使用的中文评分维度名称，将其映射到 c1~c6。
     */
    private static final Map<String, String> CRITERIA_ALIASES;

    static {
        Map<String, String> alias = new LinkedHashMap<>();
        alias.put("结构规范性", "c1");
        alias.put("内容契合度", "c2");
        alias.put("逻辑严谨性", "c3");
        alias.put("语言表达", "c4");
        alias.put("创新表现", "c5");
        alias.put("正确率", "c6");
        alias.put("准确性", "c6"); // 有些页面用“准确性”代替“正确率”
        CRITERIA_ALIASES = Collections.unmodifiableMap(alias);
    }

    @Value("${dify.grading.api-key:${dify.api-key}}")
    private String apiKey;  // 优先使用 dify.grading.api-key，如果没有则使用 dify.api-key

    @Value("${dify.base-url}")
    private String baseUrl; // 例：https://api.dify.ai/v1

    @Value("${dify.workflow.grading-id:}")
    private String gradingWorkflowId;

    @Value("${file.upload-dir}")
    private String uploadDir;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    @Autowired
    private StudentAnswerRepository studentAnswerRepository;

    @Autowired
    private AiGradingResultRepository aiGradingResultRepository;

    private final ExecutorService executor = Executors.newFixedThreadPool(5);

    /**
     * 构建调用 Dify 工作流的 URL
     * - 如果未配置 workflowId，则调用 /workflows/run，使用 Dify 当前 App 最新发布版本
     * - 如果配置了 workflowId，则显式调用该 workflow
     */
    private String buildWorkflowUrl() {
        if (gradingWorkflowId == null || gradingWorkflowId.isBlank()) {
            logger.info("[buildWorkflowUrl] 未配置 gradingWorkflowId，使用 Dify 默认的 /workflows/run 接口");
            return String.format("%s/workflows/run", baseUrl);
        }
        logger.info("[buildWorkflowUrl] 使用显式 workflowId 调用: {}", gradingWorkflowId);
        return String.format("%s/workflows/%s/run", baseUrl, gradingWorkflowId);
    }

    /**
     * 获取任务下所有学生的智能批改结果（来自远程仓库）
     */
    public TaskAiScoreResultResponse getTaskAiScoreResults(Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("任务不存在"));

        List<Submission> submissions = submissionRepository.findByTaskId(taskId);
        logger.info("[getTaskAiScoreResults] taskId={}, submissionCount={}", taskId, submissions.size());
        Long courseId = task.getCourse() != null ? task.getCourse().getCourseId() : null;
        logger.info("[getTaskAiScoreResults] taskId={}, courseId={}", taskId, courseId);
        List<StudentCourse> studentCourses = courseId == null
                ? Collections.emptyList()
                : studentCourseRepository.findByCourseCourseIdWithStudent(courseId);
        logger.info("[getTaskAiScoreResults] taskId={}, studentCoursesCount={}", taskId, studentCourses.size());

        TaskAiScoreResultResponse response = new TaskAiScoreResultResponse();
        response.setTaskId(task.getId());
        response.setTaskTitle(task.getTitle());
        response.setTaskDescription(task.getDescription());

        List<TaskAiScoreResultResponse.StudentAiScoreResult> studentResults = new ArrayList<>();
        Map<Long, Submission> submissionMap = new HashMap<>();
        for (Submission submission : submissions) {
            Student student = submission.getStudent();
            if (student != null && student.getStudentId() != null) {
                submissionMap.putIfAbsent(student.getStudentId(), submission);
            }
        }

        Set<Long> processedStudentIds = new HashSet<>();
        for (StudentCourse sc : studentCourses) {
            Student student = sc.getStudent();
            if (student == null || student.getStudentId() == null) {
                continue;
            }
            processedStudentIds.add(student.getStudentId());
            Submission submission = submissionMap.get(student.getStudentId());
            studentResults.add(buildStudentResult(student, submission));
        }

        for (Submission submission : submissions) {
            Student student = submission.getStudent();
            if (student == null || student.getStudentId() == null) {
                continue;
            }
            if (processedStudentIds.add(student.getStudentId())) {
                studentResults.add(buildStudentResult(student, submission));
            }
        }
        logger.info("[getTaskAiScoreResults] taskId={}, totalStudentResults={}", taskId, studentResults.size());
        response.setStudentResults(studentResults);
        response.setTotalStudents(studentResults.size());
        int submittedCount = (int) studentResults.stream().filter(r -> r.getSubmissionId() != null).count();
        response.setSubmittedCount(submittedCount);
        int aiGradedCount = (int) studentResults.stream().filter(r -> Boolean.TRUE.equals(r.getHasAiScore())).count();
        response.setAiGradedCount(aiGradedCount);
        int needReviewCount = (int) studentResults.stream()
                .filter(r -> Boolean.TRUE.equals(r.getHasAiScore()) && r.getFeedback() == null)
                .count();
        response.setNeedReviewCount(needReviewCount);
        List<Double> scores = studentResults.stream()
                .map(r -> r.getTotalGrade() == null ? null : r.getTotalGrade().doubleValue())
                .filter(Objects::nonNull)
                .toList();
        response.setAverageScore(scores.isEmpty() ? 0.0 :
                scores.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
        response.setMaxScore(scores.isEmpty() ? 0.0 : scores.stream().mapToDouble(Double::doubleValue).max().orElse(0.0));
        response.setMinScore(scores.isEmpty() ? 0.0 : scores.stream().mapToDouble(Double::doubleValue).min().orElse(0.0));
        return response;
    }

    private TaskAiScoreResultResponse.StudentAiScoreResult buildStudentResult(Student student, Submission submission) {
            TaskAiScoreResultResponse.StudentAiScoreResult studentResult = new TaskAiScoreResultResponse.StudentAiScoreResult();
            studentResult.setStudentId(student.getStudentId());
            studentResult.setStudentName(student.getStudentName());
        if (submission != null) {
            studentResult.setSubmissionId(submission.getId());
            studentResult.setSubmittedAt(submission.getSubmittedAt());
            studentResult.setTotalGrade(submission.getGrade());
            studentResult.setFeedback(submission.getFeedback());
            List<TaskAiScoreResultResponse.FileScoreInfo> fileScores = parseAiScores(submission);
            studentResult.setFileScores(fileScores);
            studentResult.setHasAiScore(fileScores != null && !fileScores.isEmpty());
        } else {
            studentResult.setHasAiScore(false);
            studentResult.setFileScores(Collections.emptyList());
        }
        return studentResult;
    }

    private List<TaskAiScoreResultResponse.FileScoreInfo> parseAiScores(Submission sub) {
        if (sub == null) {
            return Collections.emptyList();
        }
            String aiScoreJson = sub.getReportAiScore();
        if (aiScoreJson == null || aiScoreJson.trim().isEmpty()) {
            return Collections.emptyList();
        }
                try {
                    List<Map<String, Object>> aiScoreList = objectMapper.readValue(aiScoreJson, new TypeReference<List<Map<String, Object>>>(){});
                    List<FileMeta> fileInfoList = parseFilePathJson(sub.getFilePath());
            List<TaskAiScoreResultResponse.FileScoreInfo> fileScores = new ArrayList<>();
                    for (int i = 0; i < aiScoreList.size(); i++) {
                        Map<String, Object> aiScore = aiScoreList.get(i);
                        TaskAiScoreResultResponse.FileScoreInfo fileScore = new TaskAiScoreResultResponse.FileScoreInfo();
                        fileScore.setIndex((Integer) aiScore.getOrDefault("index", i));
                        fileScore.setPaperGrade(toInteger(aiScore.get("paperGrade")));
                        fileScore.setCompleteness(toDouble(aiScore.get("c1")));
                        fileScore.setInnovation(toDouble(aiScore.get("c2")));
                        if (fileInfoList != null && fileScore.getIndex() < fileInfoList.size()) {
                            FileMeta fileInfo = fileInfoList.get(fileScore.getIndex());
                            fileScore.setFileName(fileInfo.original);
                            fileScore.setFileExtension(getFileExtension(fileInfo.original));
                            fileScore.setFilePath(fileInfo.saved);
                        }
                        fileScores.add(fileScore);
                    }
            return fileScores;
                } catch (Exception e) {
                    System.err.println("[getTaskAiScoreResults] 解析提交 " + sub.getId() + " 的智能批改结果失败: " + e.getMessage());
            return Collections.emptyList();
                }
            }

    /**
     * 确保六个评分权重都存在且归一化
     */
    private Map<String, Object> normalizeCriteria(Map<String, Object> criteria) {
        Map<String, Object> source = criteria == null ? new HashMap<>() : new HashMap<>(criteria);

        // 先将中文别名映射到 c1~c6
        for (Map.Entry<String, String> entry : CRITERIA_ALIASES.entrySet()) {
            Object value = source.get(entry.getKey());
            if (value != null && !source.containsKey(entry.getValue())) {
                source.put(entry.getValue(), value);
                logger.info("[normalizeCriteria] 检测到中文评分维度 \"{}\"，映射为 {}", entry.getKey(), entry.getValue());
            }
        }

        String[] keys = {"c1", "c2", "c3", "c4", "c5", "c6"};
        double defaultWeight = 1.0 / keys.length;
        double sum = 0.0;
        Map<String, Double> weightMap = new LinkedHashMap<>();
        for (String key : keys) {
            Object val = source.get(key);
            double weight;
            if (val == null) {
                weight = defaultWeight;
                logger.warn("[normalizeCriteria] 缺少权重参数 {}, 自动使用默认值 {}", key, defaultWeight);
            } else {
                try {
                    weight = Double.parseDouble(val.toString());
                } catch (NumberFormatException ex) {
                    logger.warn("[normalizeCriteria] 权重 {} 值不合法 ({}), 使用默认值 {}", key, val, defaultWeight);
                    weight = defaultWeight;
                }
            }
            weightMap.put(key, weight);
            sum += weight;
        }
        if (sum <= 1e-9) {
            logger.warn("[normalizeCriteria] 所有权重为0，使用平均分配");
            for (String key : keys) {
                weightMap.put(key, defaultWeight);
            }
        } else if (Math.abs(sum - 1.0) > 1e-6) {
            logger.warn("[normalizeCriteria] 权重总和为 {}，自动归一化", sum);
            for (Map.Entry<String, Double> entry : new ArrayList<>(weightMap.entrySet())) {
                weightMap.put(entry.getKey(), entry.getValue() / sum);
            }
        }
        Map<String, Object> normalized = new HashMap<>(source);
        normalized.putAll(weightMap);
        return normalized;
    }

    private List<FileMeta> loadSubmissionFiles(Submission submission) {
        String filePathJson = submission.getFilePath();
        if (filePathJson != null && !filePathJson.trim().isEmpty()) {
            try {
                List<FileMeta> files = parseFilePathJson(filePathJson);
                if (!files.isEmpty()) {
                    return files;
                }
            } catch (Exception e) {
                logger.warn("[loadSubmissionFiles] 解析 submissionId={} 的 filePath 失败: {}", submission.getId(), e.getMessage());
            }
        }
        String fallbackContent = buildFallbackContent(submission);
        if (fallbackContent == null || fallbackContent.trim().isEmpty()) {
            logger.warn("[loadSubmissionFiles] submissionId={} 无文件且无文本内容，无法批改", submission.getId());
            return Collections.emptyList();
        }
        try {
            Path virtualDir = Paths.get(uploadDir, "virtual-text");
            Files.createDirectories(virtualDir);
            String fileName = "submission_" + submission.getId() + ".txt";
            Path tempFile = virtualDir.resolve(fileName);
            Files.writeString(tempFile, fallbackContent, StandardCharsets.UTF_8);
            logger.info("[loadSubmissionFiles] submissionId={} 使用文本内容生成临时文件: {}", submission.getId(), tempFile);
            return List.of(new FileMeta(0, fileName, tempFile.toString()));
        } catch (IOException e) {
            logger.error("[loadSubmissionFiles] 生成临时文件失败, submissionId={}", submission.getId(), e);
            return Collections.emptyList();
        }
    }

    private String buildFallbackContent(Submission submission) {
        if (submission.getContent() != null && !submission.getContent().trim().isEmpty()) {
            return submission.getContent();
        }
        List<StudentAnswer> answers = studentAnswerRepository.findBySubmissionId(submission.getId());
        if (answers == null || answers.isEmpty()) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        for (StudentAnswer answer : answers) {
            builder.append("Question: ");
            if (answer.getQuestion() != null) {
                builder.append(answer.getQuestion().getId());
                if (answer.getQuestion().getBody() != null) {
                    builder.append(" - ").append(answer.getQuestion().getBody());
                }
            }
            builder.append(System.lineSeparator())
                    .append("Answer: ")
                    .append(answer.getAnswerContent() == null ? "" : answer.getAnswerContent())
                    .append(System.lineSeparator())
                    .append(System.lineSeparator());
        }
        return builder.toString();
    }

    /**
     * 针对某个任务，对该任务下所有学生的所有文件，使用同一套标准和权重进行智能批改（来自远程仓库）
     * @param taskId 任务ID
     * @param criteria 标准和权重（Map<String, Object>）
     */
    public void aiScoreTask(Long taskId, Map<String, Object> criteria) throws Exception {
        Map<String, Object> normalizedCriteria = normalizeCriteria(criteria);
        System.out.println("[aiScoreTask] 开始批改，taskId=" + taskId + ", criteria=" + normalizedCriteria);
        
        // 获取任务信息
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("任务不存在: " + taskId));
        
        // 准备题目信息（questions_info）
        List<Map<String, Object>> questionsInfo = new ArrayList<>();
        if (task.getQuiz() != null && task.getQuiz().getQuestions() != null) {
            for (Question question : task.getQuiz().getQuestions()) {
                Map<String, Object> qInfo = new HashMap<>();
                qInfo.put("questionId", question.getId());
                qInfo.put("questionText", question.getBody());
                qInfo.put("standardAnswer", question.getStandardAnswer());
                qInfo.put("maxScore", question.getDifficulty() != null ? question.getDifficulty() * 2.0 : 10.0);
                qInfo.put("questionType", question.getType() != null ? question.getType().name() : "SHORT_ANSWER");
                questionsInfo.add(qInfo);
            }
        }
        // 注意：questionsInfo 现在只作为模板，每个提交会重新构建包含学生答案的版本
        
        // 准备评分维度（scoring_points）- 将 c1-c6 转换为 workflow 期望的格式
        List<Map<String, Object>> scoringPoints = new ArrayList<>();
        String[] dimensionNames = {"结构规范性", "内容契合度", "逻辑严谨性", "语言表达", "创新表现", "准确性"};
        for (int i = 0; i < 6; i++) {
            String key = "c" + (i + 1);
            Double weight = ((Number) normalizedCriteria.get(key)).doubleValue() * 10; // 转换为 0-10 的权重
            Map<String, Object> point = new HashMap<>();
            point.put("point", dimensionNames[i]);
            point.put("weight", weight.intValue());
            scoringPoints.add(point);
        }
        String scoringPointsJson = objectMapper.writeValueAsString(scoringPoints);
        
        // 获取默认满分
        Double defaultMaxScore = 100.0; // 默认100分
        if (criteria != null && criteria.containsKey("maxScore")) {
            try {
                defaultMaxScore = Double.parseDouble(criteria.get("maxScore").toString());
            } catch (Exception e) {
                logger.warn("[aiScoreTask] 解析 maxScore 失败，使用默认值 100.0");
            }
        }
        
        String user = "test-user";
        List<Submission> submissions = submissionRepository.findByTaskId(taskId);
        System.out.println("[aiScoreTask] 查询到 submissions 数量: " + submissions.size());
        for (Submission submission : submissions) {
            // 获取该提交的所有学生答案，构建 questionId -> answerContent 的映射
            Map<Long, String> answerMap = new HashMap<>();
            List<StudentAnswer> answers = studentAnswerRepository.findBySubmissionId(submission.getId());
            if (answers != null && !answers.isEmpty()) {
                for (StudentAnswer answer : answers) {
                    if (answer.getQuestion() != null && answer.getAnswerContent() != null 
                            && !answer.getAnswerContent().trim().isEmpty()) {
                        answerMap.put(answer.getQuestion().getId(), answer.getAnswerContent().trim());
                    }
                }
            }
            logger.info("[aiScoreTask] submissionId={} 找到 {} 个学生答案", submission.getId(), answerMap.size());
            
            // 为当前提交重新构建 questions_info，将学生答案嵌入到每个题目中
            List<Map<String, Object>> submissionQuestionsInfo = new ArrayList<>();
            if (task.getQuiz() != null && task.getQuiz().getQuestions() != null) {
                for (Question question : task.getQuiz().getQuestions()) {
                    Map<String, Object> qInfo = new HashMap<>();
                    qInfo.put("questionId", question.getId());
                    qInfo.put("questionText", question.getBody());
                    qInfo.put("standardAnswer", question.getStandardAnswer());
                    qInfo.put("maxScore", question.getDifficulty() != null ? question.getDifficulty() * 2.0 : 10.0);
                    qInfo.put("questionType", question.getType() != null ? question.getType().name() : "SHORT_ANSWER");
                    
                    // 添加该题目的学生答案
                    String studentAnswer = answerMap.getOrDefault(question.getId(), "（未作答）");
                    qInfo.put("studentAnswer", studentAnswer);
                    
                    submissionQuestionsInfo.add(qInfo);
                }
            }
            String submissionQuestionsInfoJson = objectMapper.writeValueAsString(submissionQuestionsInfo);
            
            // 构建一个汇总的学生答案文本（用于兼容旧格式）
            StringBuilder studentAnswerTextBuilder = new StringBuilder();
            for (Map<String, Object> qInfo : submissionQuestionsInfo) {
                String qId = String.valueOf(qInfo.get("questionId"));
                String studentAns = (String) qInfo.get("studentAnswer");
                if (!"（未作答）".equals(studentAns)) {
                    studentAnswerTextBuilder.append("题目 ").append(qId).append(" 答案: ").append(studentAns).append("\n");
                }
            }
            String studentAnswerText = studentAnswerTextBuilder.toString().trim();
            if (studentAnswerText.isEmpty()) {
                studentAnswerText = "（未作答）";
            }
            
            logger.info("[aiScoreTask] submissionId={} 学生答案汇总长度: {}, 题目数: {}", 
                    submission.getId(), studentAnswerText.length(), submissionQuestionsInfo.size());
            
            // 输出 questions_info 的预览（前500个字符）用于调试
            String questionsPreview = submissionQuestionsInfoJson.length() > 500 
                    ? submissionQuestionsInfoJson.substring(0, 500) + "..." 
                    : submissionQuestionsInfoJson;
            logger.info("[aiScoreTask] submissionId={} questions_info 预览: {}", submission.getId(), questionsPreview);
            
            List<FileMeta> files = loadSubmissionFiles(submission);
            if (files.isEmpty()) {
                System.out.println("[aiScoreTask] submissionId=" + submission.getId() + " 没有可批改的文件或文本内容，跳过");
                continue;
            }
            System.out.println("[aiScoreTask] submissionId=" + submission.getId() + " 文件数: " + files.size());

            List<ReportAiScore> aiScores = new ArrayList<>();
            for (FileMeta file : files) {
                try {
                    String absPath = resolveAbsolutePath(file.saved);
                    System.out.println("[aiScoreTask] 上传文件: " + absPath);
                    String uploadFileId = uploadFileToDify(absPath, user);
                    System.out.println("[aiScoreTask] 上传成功，upload_file_id=" + uploadFileId);
                    
                    // 按照 workflow 期望的格式构建 inputs
                    Map<String, Object> fileInput = new HashMap<>();
                    fileInput.put("transfer_method", "local_file");
                    fileInput.put("upload_file_id", uploadFileId);
                    fileInput.put("type", "document");
                    
                    Map<String, Object> inputs = new HashMap<>();
                    // 使用包含学生答案的 questions_info（每个题目都包含对应的学生答案）
                    inputs.put("questions_info", submissionQuestionsInfoJson);
                    inputs.put("scoring_points", scoringPointsJson);
                    // 同时保留 student_answer_text 字段以兼容旧格式
                    inputs.put("student_answer_text", studentAnswerText);
                    inputs.put("default_max_score", defaultMaxScore);
                    // 可选：如果有文件，也传入文件列表
                    List<Map<String, Object>> fileList = new ArrayList<>();
                    fileList.add(fileInput);
                    inputs.put("student_answer_file", fileList);
                    
                    ReportAiScore score = callDifyApiWithInputs(inputs, user, file.index);
                    aiScores.add(score);
                } catch (Exception e) {
                    System.out.println("[aiScoreTask] 文件处理异常: " + e.getMessage());
                    e.printStackTrace();
                }
            }
            aiScores.sort(Comparator.comparingInt(r -> r.index));

            // 保存批改结果 & 同步一份概览到 ai_grading_results，供“教师复核”功能使用
            if (!aiScores.isEmpty()) {
                try {
                    String aiScoreJson = objectMapper.writeValueAsString(aiScores);
                    submission.setReportAiScore(aiScoreJson);
                    // 计算一个总体分数（多文件时取平均）
                    double avgScore = aiScores.stream()
                            .mapToInt(r -> r.paperGrade)
                            .average()
                            .orElse(0.0);
                    // 同步到 submissions.grade，方便统一展示总分
                    submission.setGrade(BigDecimal.valueOf(avgScore));
                    submissionRepository.save(submission);

                    // 构造一个详细的评分 Map，写入 ai_grading_results.result_json
                    Map<String, Object> scoreMap = new LinkedHashMap<>();
                    scoreMap.put("TOTAL", avgScore);
                    
                    // 汇总所有文件的各维度分数（取平均）
                    double avgC1 = aiScores.stream().mapToDouble(r -> r.c1).average().orElse(0.0);
                    double avgC2 = aiScores.stream().mapToDouble(r -> r.c2).average().orElse(0.0);
                    double avgC3 = aiScores.stream().mapToDouble(r -> r.c3).average().orElse(0.0);
                    double avgC4 = aiScores.stream().mapToDouble(r -> r.c4).average().orElse(0.0);
                    double avgC5 = aiScores.stream().mapToDouble(r -> r.c5).average().orElse(0.0);
                    double avgC6 = aiScores.stream().mapToDouble(r -> r.c6).average().orElse(0.0);
                    
                    scoreMap.put("c1", avgC1);
                    scoreMap.put("c2", avgC2);
                    scoreMap.put("c3", avgC3);
                    scoreMap.put("c4", avgC4);
                    scoreMap.put("c5", avgC5);
                    scoreMap.put("c6", avgC6);
                    
                    // 保存每个文件的详细信息
                    List<Map<String, Object>> fileDetails = new ArrayList<>();
                    for (ReportAiScore s : aiScores) {
                        Map<String, Object> fileDetail = new LinkedHashMap<>();
                        fileDetail.put("index", s.index);
                        fileDetail.put("paperGrade", s.paperGrade);
                        fileDetail.put("c1", s.c1);
                        fileDetail.put("c2", s.c2);
                        fileDetail.put("c3", s.c3);
                        fileDetail.put("c4", s.c4);
                        fileDetail.put("c5", s.c5);
                        fileDetail.put("c6", s.c6);
                        fileDetails.add(fileDetail);
                    }
                    scoreMap.put("files", fileDetails);

                    AiGradingResult gradingResult = new AiGradingResult();
                    gradingResult.setSubmission(submission);
                    gradingResult.setSummary("报告智能批改：总分 " + avgScore);
                    gradingResult.setRequiresReview(Boolean.TRUE);
                    gradingResult.setResultJson(objectMapper.writeValueAsString(scoreMap));
                    aiGradingResultRepository.save(gradingResult);

                    System.out.println("[aiScoreTask] submissionId=" + submission.getId() + " 批改结果已保存，成功批改文件数: " + aiScores.size() + "/" + files.size());
                } catch (Exception e) {
                    System.err.println("[aiScoreTask] 保存批改结果失败: " + e.getMessage());
                    e.printStackTrace();
                    throw e; // 重新抛出异常，让 Controller 处理
                }
            } else {
                System.out.println("[aiScoreTask] submissionId=" + submission.getId() + " 没有成功批改的文件，跳过保存");
            }
        }
        System.out.println("[aiScoreTask] 批改全部完成");
    }

    /**
     * 主入口：对某个submission的所有文件进行AI批改，criteriaList为每个文件的标准和权重
     */
    public void aiScoreSubmission(Long submissionId, List<Map<String, Object>> criteriaList) throws Exception {
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("提交记录不存在"));

        String filePathJson = submission.getFilePath();
        if (filePathJson == null || filePathJson.isEmpty()) {
            throw new IllegalArgumentException("无文件可批改");
        }

        List<FileMeta> files = parseFilePathJson(filePathJson);

        // 并发处理每个文件
        List<Future<ReportAiScore>> futures = new ArrayList<>();
        for (FileMeta file : files) {
            // 找到对应的criteria
            Map<String, Object> criteria = criteriaList.stream()
                    .filter(c -> ((Integer) c.get("index")).intValue() == file.index)
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("未找到index=" + file.index + "的标准"));
            futures.add(executor.submit(() -> callDifyApi(file, criteria)));
        }

        // 收集结果，按index排序
        List<ReportAiScore> aiScores = new ArrayList<>();
        for (Future<ReportAiScore> future : futures) {
            aiScores.add(future.get());
        }
        aiScores.sort(Comparator.comparingInt(r -> r.index));

        String aiScoreJson = objectMapper.writeValueAsString(aiScores);
        submission.setReportAiScore(aiScoreJson);
        submissionRepository.save(submission);
    }

    /**
     * 主观题辅助批改：基于文件索引调用 Dify 工作流并返回原始评分结果
     */
    public List<ReportAiScore> runSubjectiveWorkflow(Long submissionId,
                                                     Map<String, Double> criteria,
                                                     List<Integer> fileIndexes) throws Exception {
        if (criteria == null || criteria.isEmpty()) {
            throw new IllegalArgumentException("评分维度不能为空");
        }
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("提交记录不存在"));

        String filePathJson = submission.getFilePath();
        if (filePathJson == null || filePathJson.isEmpty()) {
            throw new IllegalArgumentException("无文件可批改");
        }

        List<FileMeta> files = parseFilePathJson(filePathJson);
        if (files.isEmpty()) {
            throw new IllegalArgumentException("未找到可用的文件");
        }

        List<FileMeta> targetFiles = new ArrayList<>();
        if (fileIndexes == null || fileIndexes.isEmpty()) {
            targetFiles.addAll(files);
        } else {
            for (FileMeta file : files) {
                if (fileIndexes.contains(file.index)) {
                    targetFiles.add(file);
                }
            }
        }

        if (targetFiles.isEmpty()) {
            throw new IllegalArgumentException("未匹配到指定的文件索引");
        }

        List<ReportAiScore> aiScores = new ArrayList<>();
        String user = "subjective-user";

        for (FileMeta file : targetFiles) {
            String absPath = resolveAbsolutePath(file.saved);
            String uploadFileId = uploadFileToDify(absPath, user);
            Map<String, Object> fileInput = new HashMap<>();
            fileInput.put("transfer_method", "local_file");
            fileInput.put("upload_file_id", uploadFileId);
            fileInput.put("type", "document");

            Map<String, Object> inputs = new HashMap<>();
            inputs.put("document", fileInput);  // 修复：使用 "document" 而不是 "url"
            inputs.putAll(criteria);

            ReportAiScore score = callDifyApiWithInputs(inputs, user, file.index);
            aiScores.add(score);
        }
        return aiScores;
    }

    /**
     * 分析文档并同时完成评分（合并后的工作流）
     * @param uploadFileId 上传到Dify的文件ID
     * @param user 用户标识
     * @param questionsInfo 题目信息列表（包含questionId, standardAnswer等），用于工作流匹配标准答案
     * @param scoringPoints 评分维度及权重
     * @param defaultMaxScore 默认满分
     * @return 文档分析结果（包含解析的题目和评分结果）
     */
    public DocumentAnalysisResult analyzeDocumentQuestions(String uploadFileId, String user,
                                                           List<Map<String, Object>> questionsInfo,
                                                           List<Map<String, Object>> scoringPoints,
                                                           Double defaultMaxScore) {
        Map<String, Object> inputs = new HashMap<>();
        Map<String, Object> fileInput = new HashMap<>();
        fileInput.put("transfer_method", "local_file");
        fileInput.put("upload_file_id", uploadFileId);
        fileInput.put("type", "document");
        inputs.put("document", fileInput);
        
        // 传入题目信息（标准答案等），供工作流匹配和评分
        if (questionsInfo != null && !questionsInfo.isEmpty()) {
            inputs.put("questions_info", questionsInfo);
        }
        
        // 传入评分维度和默认满分
        if (scoringPoints != null && !scoringPoints.isEmpty()) {
            inputs.put("scoring_points", scoringPoints);
        }
        if (defaultMaxScore != null) {
            inputs.put("default_max_score", defaultMaxScore);
        }
        
        return callDocQuestionWorkflow(inputs, user);
    }
    
    /**
     * 简化版本：仅解析文档，不评分（向后兼容）
     */
    public DocumentAnalysisResult analyzeDocumentQuestions(String uploadFileId, String user) {
        return analyzeDocumentQuestions(uploadFileId, user, null, null, null);
    }

    /**
     * 单题批改：一道题一道题地调用 Dify 工作流进行批改
     * @param questionInfo 单题信息（包含 questionId, questionText, standardAnswer, maxScore, questionType）
     * @param studentAnswerText 学生答案文本（可选，如果提供了文件则可以为空）
     * @param studentAnswerFileId 学生答案文件ID（可选，如果提供了文本则可以为空）
     * @param user 用户标识
     * @param scoringPoints 评分维度及权重
     * @param defaultMaxScore 默认满分
     * @return 单题批改结果
     */
    public QuestionGradingResult gradeSingleQuestion(Map<String, Object> questionInfo,
                                                      String studentAnswerText,
                                                      String studentAnswerFileId,
                                                      String user,
                                                      List<Map<String, Object>> scoringPoints,
                                                      Double defaultMaxScore) {
        Map<String, Object> inputs = new HashMap<>();
        
        // 单题信息：包装成数组格式（工作流期望 questions_info 是数组）
        // 即使只有一道题，也要包装成数组，因为工作流的"标准答案处理"节点期望数组格式
        List<Map<String, Object>> questionsInfoList = new ArrayList<>();
        questionsInfoList.add(questionInfo);
        inputs.put("questions_info", questionsInfoList);
        
        // 学生答案：优先使用文本，如果没有文本则使用文件
        if (studentAnswerText != null && !studentAnswerText.trim().isEmpty()) {
            inputs.put("student_answer_text", studentAnswerText);
        }
        
        if (studentAnswerFileId != null && !studentAnswerFileId.trim().isEmpty()) {
            Map<String, Object> fileInput = new HashMap<>();
            fileInput.put("transfer_method", "local_file");
            fileInput.put("upload_file_id", studentAnswerFileId);
            fileInput.put("type", "document");
            inputs.put("student_answer_file", fileInput);
        }
        
        // 评分维度和默认满分
        // 如果 scoringPoints 是列表，需要序列化为 JSON 字符串（工作流期望字符串格式）
        if (scoringPoints != null && !scoringPoints.isEmpty()) {
            try {
                // 确保得分点格式正确：每个得分点应包含 point 和 weight 字段
                List<Map<String, Object>> normalizedScoringPoints = new ArrayList<>();
                for (Map<String, Object> point : scoringPoints) {
                    Map<String, Object> normalizedPoint = new HashMap<>();
                    // 提取得分点名称
                    Object pointName = point.get("point");
                    if (pointName == null) {
                        pointName = point.get("name"); // 兼容其他可能的字段名
                    }
                    normalizedPoint.put("point", pointName != null ? pointName.toString() : "");
                    
                    // 提取权重
                    Object weight = point.get("weight");
                    if (weight == null) {
                        weight = point.get("score"); // 兼容其他可能的字段名
                    }
                    if (weight != null) {
                        try {
                            if (weight instanceof Number) {
                                normalizedPoint.put("weight", ((Number) weight).doubleValue());
                            } else {
                                normalizedPoint.put("weight", Double.parseDouble(weight.toString()));
                            }
                        } catch (NumberFormatException e) {
                            normalizedPoint.put("weight", 1.0); // 默认权重
                        }
                    } else {
                        normalizedPoint.put("weight", 1.0); // 默认权重
                    }
                    normalizedScoringPoints.add(normalizedPoint);
                }
                
                String scoringPointsJson = objectMapper.writeValueAsString(normalizedScoringPoints);
                inputs.put("scoring_points", scoringPointsJson);
                System.out.println("[gradeSingleQuestion] 得分点配置: " + scoringPointsJson);
            } catch (JsonProcessingException e) {
                System.out.println("[gradeSingleQuestion] 得分点序列化失败，使用原始格式: " + e.getMessage());
                // 如果序列化失败，直接传列表（让工作流处理）
                inputs.put("scoring_points", scoringPoints);
            }
        } else {
            System.out.println("[gradeSingleQuestion] 未配置得分点，使用默认评分方式");
        }
        if (defaultMaxScore != null) {
            inputs.put("default_max_score", defaultMaxScore);
            System.out.println("[gradeSingleQuestion] 默认满分: " + defaultMaxScore);
        }
        
        return callSingleQuestionWorkflow(inputs, user);
    }

    public QuestionGradingResult gradeQuestionAnswer(Question question,
                                                     StudentAnswer answer,
                                                     List<Map<String, Object>> scoringPoints,
                                                     double maxScore) throws Exception {
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("question_text", question.getBody());
        inputs.put("standard_answer", question.getStandardAnswer());
        inputs.put("student_answer", answer.getAnswerContent());
        inputs.put("max_score", maxScore);
        if (scoringPoints != null && !scoringPoints.isEmpty()) {
            inputs.put("scoring_points", scoringPoints);
        }
        return callQuestionWorkflow(inputs, "question-grader");
    }

    /**
     * 上传单个文件到 Dify，返回 upload_file_id
     */
    public String uploadFileToDify(String filePath, String user) throws Exception {
        System.out.println("[uploadFileToDify] 上传文件: " + filePath + ", user=" + user);
        RestTemplate restTemplate = new RestTemplate();
        String uploadUrl = baseUrl + "/files/upload";

        // filePath 是本地服务器的绝对路径
        File file = new File(filePath);
        if (!file.exists()) {
            System.out.println("[uploadFileToDify] 文件不存在: " + filePath);
            throw new RuntimeException("文件不存在: " + filePath);
        }

        org.springframework.util.MultiValueMap<String, Object> body = new org.springframework.util.LinkedMultiValueMap<>();
        body.add("file", new org.springframework.core.io.FileSystemResource(file));
        body.add("user", user);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.setBearerAuth(apiKey);

        HttpEntity<org.springframework.util.MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(uploadUrl, requestEntity, Map.class);
            Map result = response.getBody();
            System.out.println("[uploadFileToDify] 上传返回: " + result);
            if (result == null || !result.containsKey("id")) {
                System.out.println("[uploadFileToDify] 上传失败: " + filePath);
                throw new RuntimeException("文件上传失败: " + filePath);
            }
            return result.get("id").toString();
        } catch (Exception e) {
            System.out.println("[uploadFileToDify] 上传异常: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    /**
     * 调用 Dify 工作流 API，inputs 已包含 url（local_file结构）和所有参数
     */
    private ReportAiScore callDifyApiWithInputs(Map<String, Object> inputs, String user, int fileIndex) {
        System.out.println("[callDifyApiWithInputs] 调用workflow, fileIndex=" + fileIndex + ", inputs=" + inputs);
        try {
            System.out.println("调用 Dify workflow 的完整 inputs: " + objectMapper.writeValueAsString(inputs));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
        try {
            RestTemplate restTemplate = new RestTemplate();
            String url = buildWorkflowUrl();

            Map<String, Object> body = new HashMap<>();
            body.put("inputs", inputs);
            body.put("user", user);
            body.put("response_mode", "blocking");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            Map result = response.getBody();
            System.out.println("[callDifyApiWithInputs] workflow返回: " + result);

            if (result == null) {
                System.out.println("[callDifyApiWithInputs] 返回结果为空");
                throw new RuntimeException("AI批改返回结果为空");
            }

            // 获取 data 字段
            Map data = (Map) result.get("data");
            if (data == null) {
                System.out.println("[callDifyApiWithInputs] data字段为空");
                throw new RuntimeException("AI批改返回data字段为空");
            }

            // 获取 outputs 字段
            Map outputs = (Map) data.get("outputs");
            if (outputs == null) {
                System.out.println("[callDifyApiWithInputs] outputs字段为空");
                throw new RuntimeException("AI批改返回outputs字段为空");
            }

            // 获取 formatted_output 字段（新 workflow 格式）
            Map formattedOutput = (Map) outputs.get("formatted_output");
            // 兼容旧格式 structured_output
            Map structured = formattedOutput != null ? formattedOutput : (Map) outputs.get("structured_output");
            if (structured == null) {
                System.out.println("[callDifyApiWithInputs] formatted_output 和 structured_output 字段都为空");
                throw new RuntimeException("AI批改返回结果格式错误");
            }

            System.out.println("[callDifyApiWithInputs] 解析结果: " + structured);

            ReportAiScore score = new ReportAiScore();
            score.index = fileIndex;

            // 新格式：从 formatted_output 中提取
            if (formattedOutput != null) {
                // 获取总分
                Object totalScoreObj = structured.get("totalScore");
                if (totalScoreObj != null) {
                    double totalScore = totalScoreObj instanceof Number 
                            ? ((Number) totalScoreObj).doubleValue() 
                            : Double.parseDouble(totalScoreObj.toString());
                    score.paperGrade = (int) Math.round(totalScore);
                }
                
                // 从 questions 数组中提取所有题的评分维度分数
                // 对于报告类题目，通常所有题的评分维度分数应该汇总
                Object questionsObj = structured.get("questions");
                if (questionsObj instanceof List && !((List<?>) questionsObj).isEmpty()) {
                    // 汇总所有题的 pointScores
                    Map<String, Double> pointScoreMap = new LinkedHashMap<>();
                    
                    for (Object qObj : (List<?>) questionsObj) {
                        if (qObj instanceof Map) {
                            Map question = (Map) qObj;
                            Object pointScoresObj = question.get("pointScores");
                            if (pointScoresObj instanceof List) {
                                List<?> pointScores = (List<?>) pointScoresObj;
                                // 遍历所有评分维度，根据 point 名称映射到 c1-c6
                                for (Object psObj : pointScores) {
                                    if (psObj instanceof Map) {
                                        Map pointScore = (Map) psObj;
                                        String pointName = (String) pointScore.get("point");
                                        Object scoreObj = pointScore.get("score");
                                        
                                        if (pointName != null && scoreObj != null) {
                                            double scoreValue = scoreObj instanceof Number 
                                                    ? ((Number) scoreObj).doubleValue() 
                                                    : Double.parseDouble(scoreObj.toString());
                                            
                                            // 根据 point 名称映射到对应的 c1-c6
                                            String cKey = CRITERIA_ALIASES.get(pointName);
                                            if (cKey != null) {
                                                // 如果已经有值，累加（多题时）
                                                double existingValue = pointScoreMap.getOrDefault(cKey, 0.0);
                                                pointScoreMap.put(cKey, existingValue + scoreValue);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    
                    // 将汇总的分数设置到 score 对象
                    if (pointScoreMap.containsKey("c1")) {
                        score.c1 = pointScoreMap.get("c1");
                    }
                    if (pointScoreMap.containsKey("c2")) {
                        score.c2 = pointScoreMap.get("c2");
                    }
                    if (pointScoreMap.containsKey("c3")) {
                        score.c3 = pointScoreMap.get("c3");
                    }
                    if (pointScoreMap.containsKey("c4")) {
                        score.c4 = pointScoreMap.get("c4");
                    }
                    if (pointScoreMap.containsKey("c5")) {
                        score.c5 = pointScoreMap.get("c5");
                    }
                    if (pointScoreMap.containsKey("c6")) {
                        score.c6 = pointScoreMap.get("c6");
                    }
                    
                    logger.info("[callDifyApiWithInputs] 提取的评分维度分数: {}", pointScoreMap);
                }
            } else {
                // 旧格式：从 structured_output 中提取
            Object paperOrderObj = structured.get("paperOrder");
            if (paperOrderObj != null) {
                    score.paperOrder = paperOrderObj instanceof Number 
                            ? ((Number) paperOrderObj).intValue() 
                            : Integer.parseInt(paperOrderObj.toString());
            }

            Object paperGradeObj = structured.get("paperGrade");
            if (paperGradeObj != null) {
                    score.paperGrade = paperGradeObj instanceof Number 
                            ? ((Number) paperGradeObj).intValue() 
                            : Integer.parseInt(paperGradeObj.toString());
            }

            Object c1Obj = structured.get("c1");
            if (c1Obj != null) {
                    score.c1 = c1Obj instanceof Number 
                            ? ((Number) c1Obj).doubleValue() 
                            : Double.parseDouble(c1Obj.toString());
            }

            Object c2Obj = structured.get("c2");
            if (c2Obj != null) {
                    score.c2 = c2Obj instanceof Number 
                            ? ((Number) c2Obj).doubleValue() 
                            : Double.parseDouble(c2Obj.toString());
            }

            Object c3Obj = structured.get("c3");
            if (c3Obj != null) {
                    score.c3 = c3Obj instanceof Number 
                            ? ((Number) c3Obj).doubleValue() 
                            : Double.parseDouble(c3Obj.toString());
            }

            Object c4Obj = structured.get("c4");
            if (c4Obj != null) {
                    score.c4 = c4Obj instanceof Number 
                            ? ((Number) c4Obj).doubleValue() 
                            : Double.parseDouble(c4Obj.toString());
            }

            Object c5Obj = structured.get("c5");
            if (c5Obj != null) {
                    score.c5 = c5Obj instanceof Number 
                            ? ((Number) c5Obj).doubleValue() 
                            : Double.parseDouble(c5Obj.toString());
            }

            Object c6Obj = structured.get("c6");
            if (c6Obj != null) {
                    score.c6 = c6Obj instanceof Number 
                            ? ((Number) c6Obj).doubleValue() 
                            : Double.parseDouble(c6Obj.toString());
            }
            }

            System.out.println("[callDifyApiWithInputs] 解析成功，score: " + score);
            return score;
        } catch (Exception e) {
            System.out.println("[callDifyApiWithInputs] 调用异常: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("AI批改失败", e);
        }
    }


    /**
     * 将 /uploads/xxx.pdf 转为本地绝对路径（需根据你的服务器实际路径实现）
     */
    public String resolveAbsolutePath(String savedPath) {
        if (savedPath.startsWith("/uploads/")) {
            // 拼接本地绝对路径，注意去掉/uploads/前缀
            return uploadDir + savedPath.substring("/uploads".length()).replace("/", "\\");
        }
        return savedPath;
    }

    /**
     * 调用 Dify 工作流 API，返回评分结果
     * 注意：此方法使用旧的工作流格式，直接传递文件路径字符串
     * 如果工作流期望 document 对象格式，需要修改为使用 uploadFileToDify + document 格式
     */
    private ReportAiScore callDifyApi(FileMeta file, Map<String, Object> criteria) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            String url = buildWorkflowUrl(); // 注意路径

            Map<String, Object> inputs = new HashMap<>();
            // 注意：这里使用 "url" 参数，如果工作流期望 "document" 对象，需要修改
            // 新工作流应该使用：uploadFileToDify + document 格式（参考 runSubjectiveWorkflow 方法）
            inputs.put("url", file.saved);
            inputs.putAll(criteria);

            Map<String, Object> body = new HashMap<>();
            body.put("inputs", inputs);
            body.put("user", "test-user"); // 必须加上

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            Map result = response.getBody();
            if (result == null || !result.containsKey("structured_output")) {
                throw new RuntimeException("AI批改返回结果异常: " + file.original);
            }
            Map structured = (Map) result.get("structured_output");
            ReportAiScore score = new ReportAiScore();
            score.index = file.index;
            score.paperOrder = (Integer) structured.get("paperOrder");
            score.paperGrade = (Integer) structured.get("paperGrade");
            score.c1 = Double.parseDouble(structured.get("c1").toString());
            score.c2 = Double.parseDouble(structured.get("c2").toString());
            return score;
        } catch (Exception e) {
            throw new RuntimeException("AI批改失败: " + file.original, e);
        }
    }

    /**
     * 解析filePath字段
     */
    public List<FileMeta> parseFilePathJson(String filePathJson) throws Exception {
        try {
            ObjectMapper mapper = new ObjectMapper();
            List<FileMeta> files = new ArrayList<>();
            if (filePathJson.trim().startsWith("[")) {
                JsonNode jsonArray = mapper.readTree(filePathJson);
                for (JsonNode fileNode : jsonArray) {
                    int index = fileNode.has("index") ? fileNode.get("index").asInt() : 0;
                    String original = fileNode.has("original") ? fileNode.get("original").asText() : "";
                    String saved = fileNode.has("saved") ? fileNode.get("saved").asText() : "";
                    files.add(new FileMeta(index, original, saved));
                }
            } else if (filePathJson.trim().startsWith("{")) {
                JsonNode jsonNode = mapper.readTree(filePathJson);
                String original = jsonNode.has("original") ? jsonNode.get("original").asText() : "";
                String saved = jsonNode.has("saved") ? jsonNode.get("saved").asText() : "";
                files.add(new FileMeta(0, original, saved));
            }
            return files;
        } catch (Exception e) {
            throw new RuntimeException("解析文件路径JSON失败: " + e.getMessage(), e);
        }
    }

    // 辅助方法：获取文件扩展名
    private String getFileExtension(String fileName) {
        if (fileName == null) return "";
        int idx = fileName.lastIndexOf('.');
        return idx >= 0 ? fileName.substring(idx + 1) : "";
    }

    // 辅助方法：安全转换为Integer
    private Integer toInteger(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Integer) return (Integer) obj;
        if (obj instanceof Number) return ((Number) obj).intValue();
        return Integer.parseInt(obj.toString());
    }

    // 辅助方法：安全转换为Double
    private Double toDouble(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Double) return (Double) obj;
        if (obj instanceof Number) return ((Number) obj).doubleValue();
        return Double.parseDouble(obj.toString());
    }

    private QuestionGradingResult callQuestionWorkflow(Map<String, Object> inputs, String user) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            String url = buildWorkflowUrl();

            Map<String, Object> body = new HashMap<>();
            body.put("inputs", inputs);
            body.put("user", user);
            body.put("response_mode", "blocking");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            Map result = response.getBody();
            if (result == null) {
                throw new RuntimeException("AI批改返回结果为空");
            }

            Map data = (Map) result.get("data");
            Map outputs = data == null ? null : (Map) data.get("outputs");
            Map structured = outputs == null ? null : (Map) outputs.get("structured_output");
            if (structured == null) {
                throw new RuntimeException("AI批改返回structured_output为空");
            }

            QuestionGradingResult gradingResult = new QuestionGradingResult();
            gradingResult.setScore(toDouble(structured.get("finalScore")));
            Object correctObj = structured.get("isCorrect");
            gradingResult.setCorrect(correctObj != null && Boolean.parseBoolean(correctObj.toString()));
            gradingResult.setFeedback(structured.getOrDefault("feedback", "").toString());

            Object pointScoresObj = structured.get("pointScores");
            if (pointScoresObj instanceof List<?> list) {
                List<QuestionGradingResult.PointScore> pointScores = new ArrayList<>();
                for (Object item : list) {
                    if (item instanceof Map<?, ?> map) {
                        QuestionGradingResult.PointScore pointScore = new QuestionGradingResult.PointScore();
                        Object pointName = map.get("point");
                        Object pointValue = map.get("score");
                        pointScore.setPoint(pointName == null ? "" : pointName.toString());
                        pointScore.setScore(toDouble(pointValue));
                        pointScores.add(pointScore);
                    }
                }
                gradingResult.setPointScores(pointScores);
            }
            return gradingResult;
        } catch (Exception e) {
            throw new RuntimeException("AI单题批改失败: " + e.getMessage(), e);
        }
    }

    /**
     * 调用单题批改工作流（新的单题批改模式）
     * 工作流返回格式：data.outputs.structured_output.questions[0]
     */
    private QuestionGradingResult callSingleQuestionWorkflow(Map<String, Object> inputs, String user) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            String url = buildWorkflowUrl();

            Map<String, Object> body = new HashMap<>();
            body.put("inputs", inputs);
            body.put("user", user);
            body.put("response_mode", "blocking");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            Map result = response.getBody();
            if (result == null) {
                throw new RuntimeException("AI单题批改返回结果为空");
            }

            Map data = (Map) result.get("data");
            Map outputs = data == null ? null : (Map) data.get("outputs");
            Map structured = outputs == null ? null : (Map) outputs.get("structured_output");
            if (structured == null) {
                throw new RuntimeException("AI单题批改返回structured_output为空");
            }

            // 从 questions 数组中提取第一题的结果
            Object questionsObj = structured.get("questions");
            if (!(questionsObj instanceof List<?> questionsList) || questionsList.isEmpty()) {
                throw new RuntimeException("AI单题批改返回questions为空或格式错误");
            }

            Map<?, ?> questionResult = (Map<?, ?>) questionsList.get(0);
            QuestionGradingResult gradingResult = new QuestionGradingResult();
            
            // 解析评分结果
            gradingResult.setScore(toDouble(questionResult.get("score")));
            Object correctObj = questionResult.get("isCorrect");
            if (correctObj != null) {
                if (correctObj instanceof Boolean) {
                    gradingResult.setCorrect((Boolean) correctObj);
                } else {
                    gradingResult.setCorrect(Boolean.parseBoolean(correctObj.toString()));
                }
            }
            Object feedbackVal = questionResult.get("feedback");
            gradingResult.setFeedback(feedbackVal == null ? "" : feedbackVal.toString());

            // 解析评分点
            Object pointScoresObj = questionResult.get("pointScores");
            if (pointScoresObj instanceof List<?> pointList) {
                List<QuestionGradingResult.PointScore> pointScores = new ArrayList<>();
                for (Object pointItem : pointList) {
                    if (pointItem instanceof Map<?, ?> pointMap) {
                        QuestionGradingResult.PointScore pointScore = new QuestionGradingResult.PointScore();
                        Object pointName = pointMap.get("point");
                        pointScore.setPoint(pointName == null ? "" : pointName.toString());
                        pointScore.setScore(toDouble(pointMap.get("score")));
                        pointScores.add(pointScore);
                    }
                }
                gradingResult.setPointScores(pointScores);
            }

            return gradingResult;
        } catch (Exception e) {
            throw new RuntimeException("AI单题批改失败: " + e.getMessage(), e);
        }
    }

    private DocumentAnalysisResult callDocQuestionWorkflow(Map<String, Object> inputs, String user) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            String url = buildWorkflowUrl();

            Map<String, Object> body = new HashMap<>();
            body.put("inputs", inputs);
            body.put("user", user);
            body.put("response_mode", "blocking");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            Map result = response.getBody();
            if (result == null) {
                throw new RuntimeException("AI文档解析返回结果为空");
            }

            Map data = (Map) result.get("data");
            Map outputs = data == null ? null : (Map) data.get("outputs");
            Map structured = outputs == null ? null : (Map) outputs.get("structured_output");
            if (structured == null) {
                throw new RuntimeException("AI文档解析返回structured_output为空");
            }

            DocumentAnalysisResult analysisResult = new DocumentAnalysisResult();
            analysisResult.setSummary(structured.getOrDefault("summary", "").toString());
            analysisResult.setTotalScore(toDouble(structured.get("totalScore")));

            Object questionsObj = structured.get("questions");
            if (questionsObj instanceof List<?> list) {
                List<DocumentQuestion> questions = new ArrayList<>();
                for (Object item : list) {
                    if (item instanceof Map<?, ?> map) {
                        DocumentQuestion question = new DocumentQuestion();
                        Object qId = map.get("questionId");
                        if (qId != null) {
                            try {
                                question.setQuestionId(Long.parseLong(qId.toString()));
                            } catch (NumberFormatException ignored) {}
                        }
                        Object numberVal = map.get("questionNumber");
                        question.setQuestionNumber(numberVal == null ? "" : numberVal.toString());
                        Object textVal = map.get("questionText");
                        question.setQuestionText(textVal == null ? "" : textVal.toString());
                        Object answerVal = map.get("studentAnswer");
                        question.setStudentAnswer(answerVal == null ? "" : answerVal.toString());
                        question.setMaxScore(toDouble(map.get("maxScore")));
                        
                        // 解析评分相关字段（由工作流返回）
                        question.setScore(toDouble(map.get("score")));
                        Object correctObj = map.get("isCorrect");
                        if (correctObj != null) {
                            if (correctObj instanceof Boolean) {
                                question.setCorrect((Boolean) correctObj);
                            } else {
                                question.setCorrect(Boolean.parseBoolean(correctObj.toString()));
                            }
                        }
                        Object feedbackVal = map.get("feedback");
                        question.setFeedback(feedbackVal == null ? "" : feedbackVal.toString());
                        
                        // 解析评分点
                        Object pointScoresObj = map.get("pointScores");
                        if (pointScoresObj instanceof List<?> pointList) {
                            List<QuestionGradingResult.PointScore> pointScores = new ArrayList<>();
                            for (Object pointItem : pointList) {
                                if (pointItem instanceof Map<?, ?> pointMap) {
                                    QuestionGradingResult.PointScore pointScore = new QuestionGradingResult.PointScore();
                                    Object pointName = pointMap.get("point");
                                    pointScore.setPoint(pointName == null ? "" : pointName.toString());
                                    pointScore.setScore(toDouble(pointMap.get("score")));
                                    pointScores.add(pointScore);
                                }
                            }
                            question.setPointScores(pointScores);
                        }
                        
                        questions.add(question);
                    }
                }
                analysisResult.setQuestions(questions);
            }
            return analysisResult;
        } catch (Exception e) {
            throw new RuntimeException("AI文档解析失败: " + e.getMessage(), e);
        }
    }

    // 文件元信息
    public static class FileMeta {
        public int index;
        public String original;
        public String saved;

        public FileMeta(int index, String original, String saved) {
            this.index = index;
            this.original = original;
            this.saved = saved;
        }
    }

    // AI评分结构
    public static class ReportAiScore {
        public int index;
        public int paperOrder;
        public int paperGrade;
        public double c1;
        public double c2;
        public double c3;
        public double c4;
        public double c5;
        public double c6;

        @Override
        public String toString() {
            return "ReportAiScore{index=" + index + ", paperOrder=" + paperOrder +
                    ", paperGrade=" + paperGrade + ", c1=" + c1 + ", c2=" + c2 + 
                    ", c3=" + c3 + ", c4=" + c4 + ", c5=" + c5 + ", c6=" + c6 + "}";
        }
    }

    public static class QuestionGradingResult {
        private double score;
        private boolean correct;
        private String feedback;
        private List<PointScore> pointScores;

        public double getScore() {
            return score;
        }

        public void setScore(double score) {
            this.score = score;
        }

        public boolean isCorrect() {
            return correct;
        }

        public void setCorrect(boolean correct) {
            this.correct = correct;
        }

        public String getFeedback() {
            return feedback;
        }

        public void setFeedback(String feedback) {
            this.feedback = feedback;
        }

        public List<PointScore> getPointScores() {
            return pointScores;
        }

        public void setPointScores(List<PointScore> pointScores) {
            this.pointScores = pointScores;
        }

        public static class PointScore {
            private String point;
            private double score;

            public String getPoint() {
                return point;
            }

            public void setPoint(String point) {
                this.point = point;
            }

            public double getScore() {
                return score;
            }

            public void setScore(double score) {
                this.score = score;
            }
        }
    }

    public static class DocumentAnalysisResult {
        private List<DocumentQuestion> questions;
        private String summary;
        private Double totalScore;

        public List<DocumentQuestion> getQuestions() {
            return questions;
        }

        public void setQuestions(List<DocumentQuestion> questions) {
            this.questions = questions;
        }

        public String getSummary() {
            return summary;
        }

        public void setSummary(String summary) {
            this.summary = summary;
        }

        public Double getTotalScore() {
            return totalScore;
        }

        public void setTotalScore(Double totalScore) {
            this.totalScore = totalScore;
        }
    }

    public static class DocumentQuestion {
        private Long questionId;
        private String questionNumber;
        private String questionText;
        private String studentAnswer;
        private Double maxScore;
        // 评分相关字段（由合并后的工作流返回）
        private Double score;
        private Boolean correct;
        private String feedback;
        private List<QuestionGradingResult.PointScore> pointScores;

        public Long getQuestionId() {
            return questionId;
        }

        public void setQuestionId(Long questionId) {
            this.questionId = questionId;
        }

        public String getQuestionNumber() {
            return questionNumber;
        }

        public void setQuestionNumber(String questionNumber) {
            this.questionNumber = questionNumber;
        }

        public String getQuestionText() {
            return questionText;
        }

        public void setQuestionText(String questionText) {
            this.questionText = questionText;
        }

        public String getStudentAnswer() {
            return studentAnswer;
        }

        public void setStudentAnswer(String studentAnswer) {
            this.studentAnswer = studentAnswer;
        }

        public Double getMaxScore() {
            return maxScore;
        }

        public void setMaxScore(Double maxScore) {
            this.maxScore = maxScore;
        }

        public Double getScore() {
            return score;
        }

        public void setScore(Double score) {
            this.score = score;
        }

        public Boolean getCorrect() {
            return correct;
        }

        public void setCorrect(Boolean correct) {
            this.correct = correct;
        }

        public String getFeedback() {
            return feedback;
        }

        public void setFeedback(String feedback) {
            this.feedback = feedback;
        }

        public List<QuestionGradingResult.PointScore> getPointScores() {
            return pointScores;
        }

        public void setPointScores(List<QuestionGradingResult.PointScore> pointScores) {
            this.pointScores = pointScores;
        }
    }
}
