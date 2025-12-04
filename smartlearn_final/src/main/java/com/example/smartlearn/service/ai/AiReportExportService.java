package com.example.smartlearn.service.ai;

import com.example.smartlearn.dto.request.ExportTaskRequest;
import com.example.smartlearn.dto.response.ExportTaskResponse;
import com.example.smartlearn.model.GradingExportRecord;
import com.example.smartlearn.model.PersonalizedFeedback;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.repository.GradingExportRecordRepository;
import com.example.smartlearn.repository.PersonalizedFeedbackRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class AiReportExportService {

    private final SubmissionRepository submissionRepository;
    private final PersonalizedFeedbackRepository personalizedFeedbackRepository;
    private final GradingExportRecordRepository exportRecordRepository;

    private final Path exportDir;

    public AiReportExportService(SubmissionRepository submissionRepository,
                                 PersonalizedFeedbackRepository personalizedFeedbackRepository,
                                 GradingExportRecordRepository exportRecordRepository,
                                 @Value("${ai.export.dir:exports}") String exportDir) throws IOException {
        this.submissionRepository = submissionRepository;
        this.personalizedFeedbackRepository = personalizedFeedbackRepository;
        this.exportRecordRepository = exportRecordRepository;
        this.exportDir = Path.of(exportDir);
        Files.createDirectories(this.exportDir);
    }

    @Transactional
    public ExportTaskResponse exportTaskReport(Long taskId, ExportTaskRequest request) throws IOException {
        if (taskId == null) {
            throw new IllegalArgumentException("taskId不能为空");
        }
        String format = request.getFormat();
        if (format == null) {
            throw new IllegalArgumentException("format不能为空");
        }
        format = format.trim().toUpperCase(Locale.ROOT);
        if (!format.equals("PDF") && !format.equals("XLSX")) {
            throw new IllegalArgumentException("format 仅支持 PDF/XLSX");
        }

        List<Submission> submissions = submissionRepository.findByTaskId(taskId);
        if (submissions.isEmpty()) {
            throw new IllegalArgumentException("该任务没有提交记录");
        }

        boolean includeFeedback = request.getIncludeFeedback() == null || request.getIncludeFeedback();
        boolean notify = request.getNotify() != null && request.getNotify();

        GradingExportRecord record = new GradingExportRecord();
        record.setTaskId(taskId);
        record.setExportType("SUMMARY");
        record.setFormat(format);
        record.setIncludeFeedback(includeFeedback);
        record.setNotifyTeacher(notify);
        record.setStatus("PENDING");
        record = exportRecordRepository.save(record);

        try {
            String fileName = "task-" + taskId + "-summary-" + record.getId() + "." + format.toLowerCase();
            Path filePath = exportDir.resolve(fileName);
            writeReportFile(filePath, submissions, includeFeedback, taskId);
            record.setFilePath(filePath.toString());
            record.setStatus("COMPLETED");
            record.setCompletedAt(LocalDateTime.now());
            record.setMessage("导出成功");
        } catch (Exception e) {
            record.setStatus("FAILED");
            record.setMessage(e.getMessage());
            throw e;
        } finally {
            exportRecordRepository.save(record);
        }

        if (notify) {
            System.out.println("[AiReportExportService] 导出完成，通知教师 taskId=" + taskId);
        }

        return toResponse(record);
    }

    private void writeReportFile(Path filePath,
                                 List<Submission> submissions,
                                 boolean includeFeedback,
                                 Long taskId) throws IOException {
        StringBuilder builder = new StringBuilder();
        builder.append("Task Summary Report").append(System.lineSeparator());
        builder.append("Generated At: ").append(LocalDateTime.now()).append(System.lineSeparator());
        builder.append("Total Submissions: ").append(submissions.size()).append(System.lineSeparator()).append(System.lineSeparator());

        for (Submission submission : submissions) {
            builder.append("Student: ").append(submission.getStudent().getStudentName())
                    .append(" (ID: ").append(submission.getStudent().getStudentId()).append(")").append(System.lineSeparator());
            builder.append("Score: ").append(submission.getGrade()).append(System.lineSeparator());
            builder.append("Feedback: ").append(submission.getFeedback()).append(System.lineSeparator());
            builder.append("Submitted At: ").append(submission.getSubmittedAt()).append(System.lineSeparator());
            builder.append("----").append(System.lineSeparator());
        }

        if (includeFeedback) {
            builder.append(System.lineSeparator()).append("Personalized Feedback").append(System.lineSeparator());
            List<PersonalizedFeedback> feedbackList = personalizedFeedbackRepository.findAllByTaskId(taskId);
            for (PersonalizedFeedback feedback : feedbackList) {
                builder.append("Student: ").append(feedback.getStudentId()).append(System.lineSeparator());
                builder.append("Text: ").append(feedback.getFeedbackText()).append(System.lineSeparator());
                builder.append("GeneratedAt: ").append(feedback.getGeneratedAt()).append(System.lineSeparator());
                builder.append("----").append(System.lineSeparator());
            }
        }

        Files.writeString(filePath, builder.toString(), StandardCharsets.UTF_8);
    }

    @Transactional(readOnly = true)
    public ExportTaskResponse getExportStatus(Long recordId) {
        if (recordId == null) {
            throw new IllegalArgumentException("导出记录ID不能为空");
        }
        GradingExportRecord record = exportRecordRepository.findById(recordId)
                .orElseThrow(() -> new IllegalArgumentException("导出记录不存在"));
        return toResponse(record);
    }

    private ExportTaskResponse toResponse(GradingExportRecord record) {
        ExportTaskResponse response = new ExportTaskResponse();
        response.setExportRecordId(record.getId());
        response.setTaskId(record.getTaskId());
        response.setExportType(record.getExportType());
        response.setFormat(record.getFormat());
        response.setStatus(record.getStatus());
        response.setRequestedAt(record.getRequestedAt());
        response.setCompletedAt(record.getCompletedAt());
        response.setFilePath(record.getFilePath());
        // 如果已完成，生成下载URL
        if ("COMPLETED".equals(record.getStatus()) && record.getFilePath() != null) {
            response.setDownloadUrl("/api/ai-export/download/" + record.getId());
        }
        return response;
    }
}

