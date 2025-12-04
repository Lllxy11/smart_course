package com.example.smartlearn.service.teacher;

import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.StudentAnswerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 题目使用统计服务
 * 提供题目的使用次数、答题正确率等统计信息
 */
@Service
@Transactional(readOnly = true)
public class QuestionStatisticsService {

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private StudentAnswerRepository studentAnswerRepository;

    /**
     * 获取题目使用统计信息
     */
    public QuestionStatisticsResponse getQuestionStatistics(Long questionId, Long teacherId) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("题目不存在"));

        // 验证权限
        if (!question.getCourse().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限查看此题目的统计信息");
        }

        QuestionStatisticsResponse response = new QuestionStatisticsResponse();
        response.setQuestionId(questionId);
        response.setQuestionTitle(extractQuestionTitle(question));

        // 1. 使用次数统计
        Long quizCount = quizRepository.countQuizzesByQuestionId(questionId);
        response.setUsedInQuizzes(quizCount != null ? quizCount.intValue() : 0);

        List<Long> quizIds = quizRepository.findQuizIdsByQuestionId(questionId);
        response.setQuizIds(quizIds);

        // 2. 答题统计
        Long totalAttempts = studentAnswerRepository.countByQuestionId(questionId);
        response.setTotalAttempts(totalAttempts != null ? totalAttempts.intValue() : 0);

        Long correctAttempts = studentAnswerRepository.countCorrectByQuestionId(questionId);
        response.setCorrectAttempts(correctAttempts != null ? correctAttempts.intValue() : 0);

        Long wrongAttempts = studentAnswerRepository.countWrongByQuestionId(questionId);
        response.setWrongAttempts(wrongAttempts != null ? wrongAttempts.intValue() : 0);

        // 3. 正确率计算
        if (totalAttempts != null && totalAttempts > 0) {
            double correctRate = (double) correctAttempts / totalAttempts * 100;
            response.setCorrectRate(BigDecimal.valueOf(correctRate).setScale(2, RoundingMode.HALF_UP));
        } else {
            response.setCorrectRate(BigDecimal.ZERO);
        }

        // 4. 选项分布统计（仅选择题）
        if (question.getType() == Question.QuestionType.SINGLE_CHOICE || 
            question.getType() == Question.QuestionType.MULTI_CHOICE) {
            Map<String, Integer> optionDistribution = getOptionDistribution(questionId);
            response.setOptionDistribution(optionDistribution);
        }

        return response;
    }

    /**
     * 获取选项分布统计
     */
    private Map<String, Integer> getOptionDistribution(Long questionId) {
        List<com.example.smartlearn.model.StudentAnswer> answers = 
                studentAnswerRepository.findByQuestionId(questionId);
        
        Map<String, Integer> distribution = new HashMap<>();
        for (com.example.smartlearn.model.StudentAnswer answer : answers) {
            String answerContent = answer.getAnswerContent();
            if (answerContent != null && !answerContent.trim().isEmpty()) {
                distribution.put(answerContent, 
                        distribution.getOrDefault(answerContent, 0) + 1);
            }
        }
        
        return distribution;
    }

    /**
     * 提取题目标题（从body中提取）
     */
    private String extractQuestionTitle(Question question) {
        if (question.getBody() == null || question.getBody().trim().isEmpty()) {
            return "题目ID: " + question.getId();
        }
        
        try {
            String body = question.getBody().trim();
            if (body.startsWith("{") || body.startsWith("[")) {
                com.fasterxml.jackson.databind.ObjectMapper mapper = 
                        new com.fasterxml.jackson.databind.ObjectMapper();
                com.fasterxml.jackson.databind.JsonNode jsonNode = mapper.readTree(body);
                if (jsonNode.has("stem")) {
                    String stem = jsonNode.get("stem").asText();
                    return stem.length() > 50 ? stem.substring(0, 50) + "..." : stem;
                }
                if (jsonNode.has("question")) {
                    String questionText = jsonNode.get("question").asText();
                    return questionText.length() > 50 ? questionText.substring(0, 50) + "..." : questionText;
                }
            }
            return body.length() > 50 ? body.substring(0, 50) + "..." : body;
        } catch (Exception e) {
            return "题目ID: " + question.getId();
        }
    }

    /**
     * 题目统计响应DTO
     */
    public static class QuestionStatisticsResponse {
        private Long questionId;
        private String questionTitle;
        private Integer usedInQuizzes; // 被多少张试卷使用
        private List<Long> quizIds; // 使用的试卷ID列表
        private Integer totalAttempts; // 总答题次数
        private Integer correctAttempts; // 正确答题次数
        private Integer wrongAttempts; // 错误答题次数
        private BigDecimal correctRate; // 正确率（百分比）
        private Map<String, Integer> optionDistribution; // 选项分布（仅选择题）

        // Getters and Setters
        public Long getQuestionId() {
            return questionId;
        }

        public void setQuestionId(Long questionId) {
            this.questionId = questionId;
        }

        public String getQuestionTitle() {
            return questionTitle;
        }

        public void setQuestionTitle(String questionTitle) {
            this.questionTitle = questionTitle;
        }

        public Integer getUsedInQuizzes() {
            return usedInQuizzes;
        }

        public void setUsedInQuizzes(Integer usedInQuizzes) {
            this.usedInQuizzes = usedInQuizzes;
        }

        public List<Long> getQuizIds() {
            return quizIds;
        }

        public void setQuizIds(List<Long> quizIds) {
            this.quizIds = quizIds;
        }

        public Integer getTotalAttempts() {
            return totalAttempts;
        }

        public void setTotalAttempts(Integer totalAttempts) {
            this.totalAttempts = totalAttempts;
        }

        public Integer getCorrectAttempts() {
            return correctAttempts;
        }

        public void setCorrectAttempts(Integer correctAttempts) {
            this.correctAttempts = correctAttempts;
        }

        public Integer getWrongAttempts() {
            return wrongAttempts;
        }

        public void setWrongAttempts(Integer wrongAttempts) {
            this.wrongAttempts = wrongAttempts;
        }

        public BigDecimal getCorrectRate() {
            return correctRate;
        }

        public void setCorrectRate(BigDecimal correctRate) {
            this.correctRate = correctRate;
        }

        public Map<String, Integer> getOptionDistribution() {
            return optionDistribution;
        }

        public void setOptionDistribution(Map<String, Integer> optionDistribution) {
            this.optionDistribution = optionDistribution;
        }
    }
}

