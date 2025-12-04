package com.example.smartlearn.service;

import com.example.smartlearn.dto.response.ScoreOverviewResponse;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ScoreOverviewService {

    private final TaskRepository taskRepository;
    private final SubmissionRepository submissionRepository;

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public ScoreOverviewService(TaskRepository taskRepository,
                                SubmissionRepository submissionRepository) {
        this.taskRepository = taskRepository;
        this.submissionRepository = submissionRepository;
    }

    @Transactional(readOnly = true)
    public ScoreOverviewResponse getScoreOverview(String quizIdParam,
                                                  Long courseId,
                                                  Long studentId) {
        if (studentId == null) {
            throw new IllegalArgumentException("studentId 不能为空");
        }
        List<Long> quizIds = parseQuizIds(quizIdParam);
        if (quizIds.isEmpty()) {
            throw new IllegalArgumentException("quizId 参数不能为空");
        }

        Map<Long, Task> taskMap = taskRepository.findAllById(quizIds).stream()
                .filter(task -> task.getType() == Task.TaskType.QUIZ)
                .collect(Collectors.toMap(Task::getId, task -> task));

        List<Submission> studentSubmissions = submissionRepository.findByStudentStudentId(studentId);

        List<ScoreOverviewResponse.QuizOverview> overviewList = new ArrayList<>();
        for (Long quizId : quizIds) {
            Task task = taskMap.get(quizId);
            if (task == null) {
                continue;
            }
            if (courseId != null) {
                Course course = task.getCourse();
                if (course == null || !courseId.equals(course.getCourseId())) {
                    continue;
                }
            }

            List<Submission> studentQuizSubmissions =
                    submissionRepository.findByStudentStudentIdAndTaskId(studentId, quizId);
            if (studentQuizSubmissions.isEmpty()) {
                continue;
            }
            Submission studentSubmission = latestSubmission(studentQuizSubmissions);
            double studentScore = toScore(studentSubmission.getGrade());

            List<Submission> allQuizSubmissions = submissionRepository.findByTaskId(quizId);
            int classRank = calculateRank(allQuizSubmissions, studentSubmission);

            String trend = calculateTrend(studentSubmission, studentSubmissions);

            ScoreOverviewResponse.QuizOverview quizOverview = new ScoreOverviewResponse.QuizOverview();
            quizOverview.setQuizId(task.getId());
            quizOverview.setQuizName(resolveQuizName(task));
            quizOverview.setQuizTime(resolveQuizTime(task));
            quizOverview.setTotalScore(studentScore);
            quizOverview.setCourseScores(Collections.singletonList(
                    buildCourseScore(task, studentScore)
            ));
            quizOverview.setClassRank(classRank);
            quizOverview.setGradeRank(classRank);
            quizOverview.setTrend(trend);

            overviewList.add(quizOverview);
        }

        ScoreOverviewResponse response = new ScoreOverviewResponse();
        response.setQuizList(overviewList);
        return response;
    }

    private List<Long> parseQuizIds(String quizIdParam) {
        if (quizIdParam == null || quizIdParam.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String[] tokens = quizIdParam.split(",");
        List<Long> ids = new ArrayList<>();
        for (String token : tokens) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) continue;
            try {
                ids.add(Long.parseLong(trimmed));
            } catch (NumberFormatException ignored) {
            }
        }
        return ids;
    }

    private Submission latestSubmission(List<Submission> submissions) {
        return submissions.stream()
                .sorted(Comparator.comparing(Submission::getSubmittedAt,
                        Comparator.nullsLast(LocalDateTime::compareTo))
                        .reversed())
                .findFirst()
                .orElse(submissions.get(0));
    }

    private double toScore(BigDecimal grade) {
        return grade == null ? 0D : grade.doubleValue();
    }

    private int calculateRank(List<Submission> submissions, Submission target) {
        List<Submission> sorted = submissions.stream()
                .sorted(Comparator.comparing(Submission::getGrade,
                                Comparator.nullsLast(BigDecimal::compareTo))
                        .reversed())
                .collect(Collectors.toList());
        int rank = 1;
        for (Submission submission : sorted) {
            if (Objects.equals(submission.getId(), target.getId())) {
                return rank;
            }
            rank++;
        }
        return rank;
    }

    private String calculateTrend(Submission currentSubmission, List<Submission> allSubmissions) {
        LocalDateTime currentTime = currentSubmission.getSubmittedAt();
        double currentScore = toScore(currentSubmission.getGrade());

        Submission previous = allSubmissions.stream()
                .filter(sub -> !Objects.equals(sub.getId(), currentSubmission.getId()))
                .filter(sub -> {
                    if (currentTime == null || sub.getSubmittedAt() == null) {
                        return true;
                    }
                    return sub.getSubmittedAt().isBefore(currentTime);
                })
                .sorted(Comparator.comparing(Submission::getSubmittedAt,
                        Comparator.nullsLast(LocalDateTime::compareTo)).reversed())
                .findFirst()
                .orElse(null);

        if (previous == null) {
            return "首次";
        }
        double previousScore = toScore(previous.getGrade());
        if (currentScore > previousScore + 0.01) {
            return "进步";
        } else if (currentScore + 0.01 < previousScore) {
            return "下降";
        }
        return "持平";
    }

    private String resolveQuizName(Task task) {
        if (task.getQuiz() != null && task.getQuiz().getTitle() != null) {
            return task.getQuiz().getTitle();
        }
        return task.getTitle();
    }

    private String resolveQuizTime(Task task) {
        LocalDateTime time = task.getDueDate() != null ? task.getDueDate() : task.getCreatedAt();
        if (time == null) {
            return null;
        }
        return DATE_TIME_FORMATTER.format(time);
    }

    private ScoreOverviewResponse.CourseScore buildCourseScore(Task task, double studentScore) {
        ScoreOverviewResponse.CourseScore courseScore = new ScoreOverviewResponse.CourseScore();
        if (task.getCourse() != null) {
            courseScore.setCourseId(task.getCourse().getCourseId());
            courseScore.setCourseName(task.getCourse().getName());
        }
        courseScore.setScore(studentScore);
        if (task.getQuiz() != null && task.getQuiz().getTotalPoints() != null) {
            courseScore.setFullScore(task.getQuiz().getTotalPoints().doubleValue());
        } else {
            courseScore.setFullScore(100D);
        }
        return courseScore;
    }
}




















