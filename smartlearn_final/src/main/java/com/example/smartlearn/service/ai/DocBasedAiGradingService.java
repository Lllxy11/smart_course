package com.example.smartlearn.service.ai;

import com.example.smartlearn.dto.request.BatchQuestionAiRequest;
import com.example.smartlearn.dto.response.DocBasedAiResponse;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.StudentAnswer;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.StudentAnswerRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.service.teacher.ReportAiScoreService;
import com.example.smartlearn.service.teacher.ReportAiScoreService.DocumentAnalysisResult;
import com.example.smartlearn.service.teacher.ReportAiScoreService.DocumentQuestion;
import com.example.smartlearn.service.teacher.ReportAiScoreService.QuestionGradingResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DocBasedAiGradingService {

    private final SubmissionRepository submissionRepository;
    private final QuestionRepository questionRepository;
    private final StudentAnswerRepository studentAnswerRepository;
    private final ReportAiScoreService reportAiScoreService;

    public DocBasedAiGradingService(SubmissionRepository submissionRepository,
                                    QuestionRepository questionRepository,
                                    StudentAnswerRepository studentAnswerRepository,
                                    ReportAiScoreService reportAiScoreService) {
        this.submissionRepository = submissionRepository;
        this.questionRepository = questionRepository;
        this.studentAnswerRepository = studentAnswerRepository;
        this.reportAiScoreService = reportAiScoreService;
    }

    @Transactional
    public DocBasedAiResponse gradeTaskDocuments(Long taskId, BatchQuestionAiRequest request) throws Exception {
        if (taskId == null) {
            throw new IllegalArgumentException("taskId不能为空");
        }
        List<Submission> submissions = submissionRepository.findByTaskId(taskId);
        if (submissions.isEmpty()) {
            throw new IllegalArgumentException("该任务没有提交记录");
        }

        Set<Long> targetStudents = request != null && request.getStudentIds() != null
                ? new HashSet<>(request.getStudentIds())
                : null;

        // 准备评分参数（全局默认值）
        Double defaultMaxScore = request != null ? request.getMaxScore() : null;

        int analyzed = 0;
        int parsedQuestions = 0;
        int gradedQuestions = 0;
        List<String> summaries = new ArrayList<>();
        List<String> parsingFailures = new ArrayList<>();
        List<String> gradingFailures = new ArrayList<>();

        for (Submission submission : submissions) {
            if (targetStudents != null &&
                    !targetStudents.contains(submission.getStudent().getStudentId())) {
                continue;
            }
            List<ReportAiScoreService.FileMeta> files = parseSubmissionFiles(submission);
            if (files.isEmpty()) {
                continue;
            }
            analyzed++;
            
            // 准备题目信息（标准答案等），供工作流匹配
            List<Map<String, Object>> allQuestionsInfo = prepareQuestionsInfo(request);
            
            for (ReportAiScoreService.FileMeta file : files) {
                try {
                    String uploadId = reportAiScoreService.uploadFileToDify(resolveAbsolutePath(file.saved), "doc-parser");
                    
                    // 第一步：先解析文档，提取所有题目和答案（不评分）
                    DocumentAnalysisResult analysis = reportAiScoreService.analyzeDocumentQuestions(
                            uploadId, "doc-parser", null, null, null);
                    
                    if (analysis.getSummary() != null && !analysis.getSummary().isEmpty()) {
                        summaries.add(analysis.getSummary());
                    }
                    if (analysis.getQuestions() == null || analysis.getQuestions().isEmpty()) {
                        parsingFailures.add("文件解析失败，未提取到题目: " + file.original);
                        continue;
                    }
                    
                    // 第二步：循环每道题，单独调用单题批改工作流
                    for (DocumentQuestion docQuestion : analysis.getQuestions()) {
                        parsedQuestions++;
                        
                        // 查找对应的题目信息（标准答案等）
                        Long questionId = docQuestion.getQuestionId();
                        if (questionId == null) {
                            parsingFailures.add("题目ID缺失: " + docQuestion.getQuestionNumber());
                            continue;
                        }
                        
                        // 从题目信息列表中找到对应的题目
                        Map<String, Object> questionInfo = null;
                        for (Map<String, Object> qInfo : allQuestionsInfo) {
                            if (questionId.equals(qInfo.get("questionId"))) {
                                questionInfo = qInfo;
                                break;
                            }
                        }
                        
                        if (questionInfo == null) {
                            parsingFailures.add("未找到题目信息: " + questionId);
                            continue;
                        }
                        
                        Question question = questionRepository.findById(questionId).orElse(null);
                        if (question == null) {
                            parsingFailures.add("题目不存在: " + questionId);
                            continue;
                        }
                        
                        // 获取该题目的得分点配置（优先使用题目专用配置，否则使用全局配置）
                        List<Map<String, Object>> questionScoringPoints = request != null 
                                ? request.getScoringPointsForQuestion(questionId) 
                                : null;
                        
                        // 获取该题目的满分（优先使用题目专用配置，否则使用全局或题目默认值）
                        Double questionMaxScore = defaultMaxScore;
                        if (questionInfo.get("maxScore") != null) {
                            questionMaxScore = ((Number) questionInfo.get("maxScore")).doubleValue();
                        }
                        if (questionMaxScore == null) {
                            questionMaxScore = 10.0;
                        }
                        
                        // 调用单题批改工作流
                        try {
                            String studentAnswerText = docQuestion.getStudentAnswer();
                            // 如果学生答案在文档中，使用文本；否则可能需要使用文件
                            String studentAnswerFileId = (studentAnswerText == null || studentAnswerText.trim().isEmpty()) 
                                    ? uploadId : null;
                            
                            QuestionGradingResult gradingResult = reportAiScoreService.gradeSingleQuestion(
                                    questionInfo,
                                    studentAnswerText,
                                    studentAnswerFileId,
                                    "doc-parser",
                                    questionScoringPoints,
                                    questionMaxScore
                            );
                            
                            // 保存批改结果
                            StudentAnswer answer = studentAnswerRepository
                                    .findBySubmissionIdAndQuestionId(submission.getId(), question.getId());
                            if (answer == null) {
                                answer = new StudentAnswer();
                                answer.setSubmission(submission);
                                answer.setQuestion(question);
                            }
                            answer.setAnswerContent(studentAnswerText != null ? studentAnswerText : "");
                            answer.setScore(BigDecimal.valueOf(gradingResult.getScore()));
                            answer.setCorrect(gradingResult.isCorrect());
                            answer.setAiPendingReview(Boolean.TRUE);
                            studentAnswerRepository.save(answer);
                            gradedQuestions++;
                            
                        } catch (Exception e) {
                            gradingFailures.add("题目批改失败: " + questionId + " - " + e.getMessage());
                        }
                    }
                } catch (Exception e) {
                    parsingFailures.add("文件处理失败: " + file.original + " - " + e.getMessage());
                }
            }
        }

        DocBasedAiResponse response = new DocBasedAiResponse();
        response.setTaskId(taskId);
        response.setAnalyzedSubmissions(analyzed);
        response.setParsedQuestions(parsedQuestions);
        response.setGradedQuestions(gradedQuestions);
        response.setSummaries(summaries);
        response.setParsingFailures(parsingFailures);
        response.setGradingFailures(gradingFailures);
        return response;
    }
    
    /**
     * 准备题目信息（标准答案等），供工作流匹配和评分
     */
    private List<Map<String, Object>> prepareQuestionsInfo(BatchQuestionAiRequest request) {
        List<Map<String, Object>> questionsInfo = new ArrayList<>();
        
        // 如果指定了题目ID列表，只准备这些题目的信息
        Set<Long> targetQuestionIds = null;
        if (request != null && request.getQuestionIds() != null && !request.getQuestionIds().isEmpty()) {
            targetQuestionIds = new HashSet<>(request.getQuestionIds());
        }
        
        // 获取任务关联的所有题目
        List<Question> allQuestions = questionRepository.findAll();
        for (Question question : allQuestions) {
            if (targetQuestionIds != null && !targetQuestionIds.contains(question.getId())) {
                continue;
            }
            if (question.getStandardAnswer() == null || question.getStandardAnswer().isEmpty()) {
                continue;
            }
            Map<String, Object> qInfo = new java.util.HashMap<>();
            qInfo.put("questionId", question.getId());
            qInfo.put("questionText", question.getBody());
            qInfo.put("standardAnswer", question.getStandardAnswer());
            qInfo.put("maxScore", question.getDifficulty() != null ? question.getDifficulty() * 2.0 : 10.0);
            // 添加题目类型，用于工作流智能判断处理方式
            qInfo.put("questionType", question.getType() != null ? question.getType().name() : "SHORT_ANSWER");
            questionsInfo.add(qInfo);
        }
        return questionsInfo;
    }

    private List<ReportAiScoreService.FileMeta> parseSubmissionFiles(Submission submission) throws Exception {
        String filePathJson = submission.getFilePath();
        if (filePathJson == null || filePathJson.isEmpty()) {
            return List.of();
        }
        return reportAiScoreService.parseFilePathJson(filePathJson);
    }

    private String resolveAbsolutePath(String savedPath) {
        return reportAiScoreService.resolveAbsolutePath(savedPath);
    }
}



