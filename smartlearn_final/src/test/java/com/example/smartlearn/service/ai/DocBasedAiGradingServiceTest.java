package com.example.smartlearn.service.ai;

import com.example.smartlearn.dto.request.BatchQuestionAiRequest;
import com.example.smartlearn.dto.response.DocBasedAiResponse;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Student;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.StudentAnswerRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.service.teacher.ReportAiScoreService;
import com.example.smartlearn.service.teacher.ReportAiScoreService.DocumentAnalysisResult;
import com.example.smartlearn.service.teacher.ReportAiScoreService.DocumentQuestion;
import com.example.smartlearn.service.teacher.ReportAiScoreService.FileMeta;
import com.example.smartlearn.service.teacher.ReportAiScoreService.QuestionGradingResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocBasedAiGradingServiceTest {

    @Mock
    private SubmissionRepository submissionRepository;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private StudentAnswerRepository studentAnswerRepository;
    @Mock
    private ReportAiScoreService reportAiScoreService;
    @InjectMocks
    private DocBasedAiGradingService docBasedAiGradingService;

    private Submission submission;
    private Question question;
    private BatchQuestionAiRequest request;
    private List<Map<String, Object>> globalScoringPoints;

    @BeforeEach
    void init() {
        Student student = new Student();
        student.setStudentId(1001L);

        submission = new Submission();
        submission.setId(10L);
        submission.setStudent(student);
        submission.setFilePath("[{\"saved\":\"/uploads/doc1.docx\"}]");

        question = new Question();
        question.setId(2001L);
        question.setBody("1+1=?");
        question.setStandardAnswer("2");
        question.setDifficulty(5);
        question.setType(Question.QuestionType.SHORT_ANSWER);

        request = new BatchQuestionAiRequest();
        request.setMaxScore(10.0);
        globalScoringPoints = List.of(Map.of("point", "答案正确性", "weight", 7));
        request.setScoringPoints(globalScoringPoints);
    }

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("gradeTaskDocuments - 单个提交单题批改成功")
    void gradeTaskDocuments_success() throws Exception {
        Long taskId = 1L;

        when(submissionRepository.findByTaskId(taskId)).thenReturn(List.of(submission));
        when(questionRepository.findAll()).thenReturn(List.of(question));
        when(questionRepository.findById(question.getId())).thenReturn(Optional.of(question));

        when(reportAiScoreService.parseFilePathJson(anyString()))
                .thenReturn(List.of(new FileMeta(0, "doc.docx", "/uploads/doc.docx")));
        when(reportAiScoreService.resolveAbsolutePath(anyString())).thenReturn("/abs/doc.docx");
        when(reportAiScoreService.uploadFileToDify(anyString(), anyString())).thenReturn("upload-1");

        DocumentQuestion docQuestion = new DocumentQuestion();
        docQuestion.setQuestionId(question.getId());
        docQuestion.setQuestionNumber("1");
        docQuestion.setStudentAnswer("学生答案");
        docQuestion.setMaxScore(10.0);

        DocumentAnalysisResult analysis = new DocumentAnalysisResult();
        analysis.setSummary("解析成功");
        analysis.setQuestions(List.of(docQuestion));

        when(reportAiScoreService.analyzeDocumentQuestions(eq("upload-1"), eq("doc-parser"), isNull(), isNull(), isNull()))
                .thenReturn(analysis);

        QuestionGradingResult gradingResult = new QuestionGradingResult();
        gradingResult.setScore(8.5);
        gradingResult.setCorrect(true);
        gradingResult.setFeedback("很好");
        when(reportAiScoreService.gradeSingleQuestion(anyMap(), anyString(), any(), anyString(),
                anyList(), any())).thenReturn(gradingResult);

        when(studentAnswerRepository.findBySubmissionIdAndQuestionId(submission.getId(), question.getId()))
                .thenReturn(null);

        DocBasedAiResponse response = docBasedAiGradingService.gradeTaskDocuments(taskId, request);

        assertEquals(taskId, response.getTaskId());
        assertEquals(1, response.getAnalyzedSubmissions());
        assertEquals(1, response.getParsedQuestions());
        assertEquals(1, response.getGradedQuestions());
        assertTrue(response.getParsingFailures().isEmpty());
        assertTrue(response.getGradingFailures().isEmpty());

        ArgumentCaptor<Map<String, Object>> questionInfoCaptor =
                ArgumentCaptor.forClass((Class<Map<String, Object>>) (Class<?>) Map.class);
        verify(reportAiScoreService).gradeSingleQuestion(
                questionInfoCaptor.capture(),
                eq("学生答案"),
                isNull(),
                eq("doc-parser"),
                eq(globalScoringPoints),
                eq(10.0)
        );
        assertEquals(question.getId(), questionInfoCaptor.getValue().get("questionId"));

        verify(studentAnswerRepository).save(argThat(answer -> {
            BigDecimal score = answer.getScore();
            return answer.getSubmission().getId().equals(submission.getId())
                    && answer.getQuestion().getId().equals(question.getId())
                    && score != null && score.doubleValue() == 8.5d
                    && Boolean.TRUE.equals(answer.getAiPendingReview());
        }));
    }

    @Test
    @DisplayName("gradeTaskDocuments - taskId 为空抛出异常")
    void gradeTaskDocuments_taskIdNull() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> docBasedAiGradingService.gradeTaskDocuments(null, request));
        assertEquals("taskId不能为空", ex.getMessage());
    }

    @Test
    @DisplayName("gradeTaskDocuments - 没有提交记录抛出异常")
    void gradeTaskDocuments_noSubmissions() {
        when(submissionRepository.findByTaskId(1L)).thenReturn(List.of());
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> docBasedAiGradingService.gradeTaskDocuments(1L, request));
        assertEquals("该任务没有提交记录", ex.getMessage());
    }
}

