package com.example.smartlearn.service.ai;

import com.example.smartlearn.dto.request.SingleQuestionAiRequest;
import com.example.smartlearn.dto.response.SingleQuestionAiResponse;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.StudentAnswer;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.StudentAnswerRepository;
import com.example.smartlearn.service.teacher.ReportAiScoreService;
import com.example.smartlearn.service.teacher.ReportAiScoreService.QuestionGradingResult;
import com.example.smartlearn.service.teacher.ReportAiScoreService.QuestionGradingResult.PointScore;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class QuestionAiGradingService {

    private final StudentAnswerRepository studentAnswerRepository;
    private final QuestionRepository questionRepository;
    private final ReportAiScoreService reportAiScoreService;

    public QuestionAiGradingService(StudentAnswerRepository studentAnswerRepository,
                                    QuestionRepository questionRepository,
                                    ReportAiScoreService reportAiScoreService) {
        this.studentAnswerRepository = studentAnswerRepository;
        this.questionRepository = questionRepository;
        this.reportAiScoreService = reportAiScoreService;
    }

    public SingleQuestionAiResponse gradeSingleAnswer(Long studentAnswerId,
                                                      SingleQuestionAiRequest request) throws Exception {
        StudentAnswer answer = studentAnswerRepository.findById(studentAnswerId)
                .orElseThrow(() -> new IllegalArgumentException("学生答案不存在"));
        Question question = answer.getQuestion();
        if (question == null) {
            throw new IllegalArgumentException("答案缺少关联题目");
        }
        if (question.getStandardAnswer() == null) {
            throw new IllegalArgumentException("题目尚未配置标准答案");
        }

        double maxScore = request.getMaxScore() != null ? request.getMaxScore() : 10D;

        QuestionGradingResult result =
                reportAiScoreService.gradeQuestionAnswer(question, answer, request.getScoringPoints(), maxScore);

        answer.setScore(BigDecimal.valueOf(result.getScore()));
        answer.setCorrect(result.isCorrect());
        answer.setAiPendingReview(Boolean.TRUE);
        studentAnswerRepository.save(answer);

        SingleQuestionAiResponse response = new SingleQuestionAiResponse();
        response.setStudentAnswerId(answer.getId());
        response.setQuestionId(question.getId());
        response.setScore(result.getScore());
        response.setCorrect(result.isCorrect());
        response.setFeedback(result.getFeedback());
        if (result.getPointScores() != null) {
            List<SingleQuestionAiResponse.PointScore> dtoPoints = result.getPointScores().stream()
                    .map(this::mapPointScore)
                    .collect(Collectors.toList());
            response.setPointScores(dtoPoints);
        }
        return response;
    }

    public void confirmAiResult(Long studentAnswerId, boolean acceptScore) {
        StudentAnswer answer = studentAnswerRepository.findById(studentAnswerId)
                .orElseThrow(() -> new IllegalArgumentException("学生答案不存在"));
        if (!acceptScore) {
            answer.setScore(null);
            answer.setCorrect(null);
        }
        answer.setAiPendingReview(Boolean.FALSE);
        studentAnswerRepository.save(answer);
    }

    private SingleQuestionAiResponse.PointScore mapPointScore(PointScore src) {
        SingleQuestionAiResponse.PointScore dto = new SingleQuestionAiResponse.PointScore();
        dto.setPoint(src.getPoint());
        dto.setScore(src.getScore());
        return dto;
    }
}

