package com.example.smartlearn.service.report;

import com.example.smartlearn.dto.response.CourseGradeReportResponse;
import com.example.smartlearn.dto.response.KnowledgePointRadarResponse;
import com.example.smartlearn.dto.response.PersonalAnalysisResponse;
import com.example.smartlearn.dto.response.TeachingReviewResponse;
import com.example.smartlearn.service.student.PersonalAnalysisService;
import com.example.smartlearn.service.teacher.GradeAnalysisService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class ReportExportService {

    @Autowired
    private PersonalAnalysisService personalAnalysisService;

    @Autowired
    private GradeAnalysisService gradeAnalysisService;

    /**
     * 导出个人学情报告
     * @param studentId 学生ID
     * @param format 导出格式 (excel, word, pdf)
     * @return 导出的字节数组
     */
    public byte[] exportPersonalAnalysisReport(Long studentId, String format) throws IOException {
        PersonalAnalysisResponse response = personalAnalysisService.getPersonalAnalysis(studentId);

        switch (format.toLowerCase()) {
            case "excel":
                return generatePersonalAnalysisExcel(response);
            case "word":
                return generatePersonalAnalysisWord(response);
            case "pdf":
                // PDF导出需要额外的库，这里暂时返回Excel格式
                return generatePersonalAnalysisExcel(response);
            default:
                throw new IllegalArgumentException("不支持的导出格式: " + format);
        }
    }

    /**
     * 导出班级知识点掌握报告
     * @param courseId 课程ID
     * @param format 导出格式 (excel, word, pdf)
     * @return 导出的字节数组
     */
    public byte[] exportKnowledgePointReport(Long courseId, String format) throws IOException {
        // 获取知识点热力图数据作为班级知识点掌握报告的基础
        var heatmapResponse = gradeAnalysisService.getClassKnowledgePointMasteryHeatmap(courseId);

        switch (format.toLowerCase()) {
            case "excel":
                return generateKnowledgePointExcel(heatmapResponse);
            case "word":
                return generateKnowledgePointWord(heatmapResponse);
            case "pdf":
                // PDF导出需要额外的库，这里暂时返回Excel格式
                return generateKnowledgePointExcel(heatmapResponse);
            default:
                throw new IllegalArgumentException("不支持的导出格式: " + format);
        }
    }

    /**
     * 导出教学复盘表
     * @param courseId 课程ID
     * @param format 导出格式 (excel, word, pdf)
     * @return 导出的字节数组
     */
    public byte[] exportTeachingReview(Long courseId, String format) throws IOException {
        TeachingReviewResponse response = gradeAnalysisService.generateTeachingReview(courseId);

        switch (format.toLowerCase()) {
            case "excel":
                return generateTeachingReviewExcel(response);
            case "word":
                return generateTeachingReviewWord(response);
            case "pdf":
                // PDF导出需要额外的库，这里暂时返回Excel格式
                return generateTeachingReviewExcel(response);
            default:
                throw new IllegalArgumentException("不支持的导出格式: " + format);
        }
    }

    /**
     * 导出课程成绩报表
     * @param courseId 课程ID
     * @return 导出的字节数组
     */
    public byte[] exportCourseGradeReport(Long courseId) throws IOException {
        CourseGradeReportResponse report = gradeAnalysisService.getCourseGradeReport(courseId);

        try (Workbook workbook = new XSSFWorkbook()) {
            // 创建多个工作表
            createOverviewSheet(workbook, report, createHeaderStyle(workbook), createTitleStyle(workbook), createDataStyle(workbook));
            createStudentGradesSheet(workbook, report, createHeaderStyle(workbook), createTitleStyle(workbook), createDataStyle(workbook), createPercentageStyle(workbook));
            createTaskStatisticsSheet(workbook, report, createHeaderStyle(workbook), createTitleStyle(workbook), createDataStyle(workbook));

            // 写入字节数组
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }

    /**
     * 创建概览工作表
     */
    private void createOverviewSheet(Workbook workbook, CourseGradeReportResponse report,
                                     CellStyle headerStyle, CellStyle titleStyle, CellStyle dataStyle) {
        Sheet sheet = workbook.createSheet("课程概览");

        // 课程基本信息
        int rowNum = 0;
        Row titleRow = sheet.createRow(rowNum++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("课程成绩报表");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 5));

        rowNum++;
        createInfoRow(sheet, rowNum++, "课程名称", report.getCourseName(), dataStyle);
        createInfoRow(sheet, rowNum++, "课程代码", report.getCourseCode(), dataStyle);
        createInfoRow(sheet, rowNum++, "授课教师", report.getTeacherName(), dataStyle);
        createInfoRow(sheet, rowNum++, "生成时间",
                report.getGeneratedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), dataStyle);

        rowNum++;

        // 课程统计信息
        Row statsTitleRow = sheet.createRow(rowNum++);
        Cell statsTitleCell = statsTitleRow.createCell(0);
        statsTitleCell.setCellValue("课程统计信息");
        statsTitleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowNum-1, rowNum-1, 0, 5));

        CourseGradeReportResponse.CourseStatistics stats = report.getCourseStatistics();
        createInfoRow(sheet, rowNum++, "总学生数", String.valueOf(stats.getTotalStudents()), dataStyle);
        createInfoRow(sheet, rowNum++, "班级平均分", stats.getClassAverage().toString(), dataStyle);
        createInfoRow(sheet, rowNum++, "最高分", stats.getHighestGrade().toString(), dataStyle);
        createInfoRow(sheet, rowNum++, "最低分", stats.getLowestGrade().toString(), dataStyle);
        createInfoRow(sheet, rowNum++, "标准差", stats.getStandardDeviation().toString(), dataStyle);

        rowNum++;

        // 成绩分布
        Row distributionTitleRow = sheet.createRow(rowNum++);
        Cell distributionTitleCell = distributionTitleRow.createCell(0);
        distributionTitleCell.setCellValue("成绩分布");
        distributionTitleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowNum-1, rowNum-1, 0, 5));

        Row distributionHeaderRow = sheet.createRow(rowNum++);
        Cell cell0 = distributionHeaderRow.createCell(0);
        cell0.setCellValue("等级");
        cell0.setCellStyle(headerStyle);
        
        Cell cell1 = distributionHeaderRow.createCell(1);
        cell1.setCellValue("人数");
        cell1.setCellStyle(headerStyle);
        
        Cell cell2 = distributionHeaderRow.createCell(2);
        cell2.setCellValue("占比");
        cell2.setCellStyle(headerStyle);

        if (stats.getGradeDistribution() != null) {
            for (Map.Entry<String, Integer> entry : stats.getGradeDistribution().entrySet()) {
                Row row = sheet.createRow(rowNum++);
                Cell distCell0 = row.createCell(0);
                distCell0.setCellValue(entry.getKey());
                distCell0.setCellStyle(dataStyle);
                
                Cell distCell1 = row.createCell(1);
                distCell1.setCellValue(entry.getValue());
                distCell1.setCellStyle(dataStyle);
                
                Cell distCell2 = row.createCell(2);
                distCell2.setCellValue(String.format("%.1f%%",
                        (double) entry.getValue() / stats.getTotalStudents() * 100));
                distCell2.setCellStyle(dataStyle);
            }
        }

        // 自动调整列宽
        for (int i = 0; i < 6; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    /**
     * 创建学生成绩详情工作表
     */
    private void createStudentGradesSheet(Workbook workbook, CourseGradeReportResponse report,
                                          CellStyle headerStyle, CellStyle titleStyle,
                                          CellStyle dataStyle, CellStyle percentageStyle) {
        Sheet sheet = workbook.createSheet("学生成绩详情");

        // 表头
        Row headerRow = sheet.createRow(0);
        String[] headers = {"排名", "学号", "姓名", "总成绩", "满分", "百分比", "等级", "完成任务数", "总任务数", "完成率"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        // 数据行
        int rowNum = 1;
        for (CourseGradeReportResponse.StudentGradeInfo studentGrade : report.getStudentGrades()) {
            Row row = sheet.createRow(rowNum++);
            if (row == null) {
                row = sheet.createRow(rowNum++);
            }
            row.createCell(0).setCellValue(studentGrade.getRank());
            row.createCell(1).setCellValue(studentGrade.getStudentNumber());
            row.createCell(2).setCellValue(studentGrade.getStudentName());
            row.createCell(3).setCellValue(studentGrade.getTotalGrade().doubleValue());
            row.createCell(4).setCellValue(studentGrade.getMaxGrade().doubleValue());

            Cell percentageCell = row.createCell(5);
            percentageCell.setCellValue(studentGrade.getGradePercentage());
            percentageCell.setCellStyle(percentageStyle);

            row.createCell(6).setCellValue(studentGrade.getGradeLevel());
            row.createCell(7).setCellValue(studentGrade.getCompletedTasks());
            row.createCell(8).setCellValue(studentGrade.getTotalTasks());

            Cell completionCell = row.createCell(9);
            completionCell.setCellValue(studentGrade.getCompletionRate());
            completionCell.setCellStyle(percentageStyle);

            // 设置数据样式（在创建单元格时已经设置了样式，这里只需要确保所有单元格都有样式）
            // 注意：百分比列（5和9）已经设置了percentageStyle，不需要再设置
            for (int i = 0; i < 10; i++) {
                if (i != 5 && i != 9) { // 百分比列使用特殊样式
                    Cell cell = row.getCell(i);
                    if (cell != null) {
                        cell.setCellStyle(dataStyle);
                    } else {
                        // 如果单元格不存在，创建它并设置样式
                        row.createCell(i).setCellStyle(dataStyle);
                    }
                }
            }
        }

        // 自动调整列宽
        for (int i = 0; i < 10; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    /**
     * 创建任务统计工作表
     */
    private void createTaskStatisticsSheet(Workbook workbook, CourseGradeReportResponse report,
                                           CellStyle headerStyle, CellStyle titleStyle, CellStyle dataStyle) {
        Sheet sheet = workbook.createSheet("任务统计");

        // 表头
        Row headerRow = sheet.createRow(0);
        String[] headers = {"任务ID", "任务标题", "任务类型", "截止日期", "总学生数", "提交学生数",
                "完成学生数", "平均分", "满分", "完成率", "平均百分比"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        // 数据行
        int rowNum = 1;
        for (CourseGradeReportResponse.TaskStatistics taskStat : report.getTaskStatistics()) {
            Row row = sheet.createRow(rowNum++);

            row.createCell(0).setCellValue(taskStat.getTaskId());
            row.createCell(1).setCellValue(taskStat.getTaskTitle());
            row.createCell(2).setCellValue(taskStat.getTaskType());

            // 处理可能为null的dueDate
            if (taskStat.getDueDate() != null) {
                row.createCell(3).setCellValue(taskStat.getDueDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            } else {
                row.createCell(3).setCellValue("无截止日期");
            }

            row.createCell(4).setCellValue(taskStat.getTotalStudents());
            row.createCell(5).setCellValue(taskStat.getSubmittedStudents());
            row.createCell(6).setCellValue(taskStat.getCompletedStudents());

            if (taskStat.getAverageScore() != null) {
                row.createCell(7).setCellValue(taskStat.getAverageScore().doubleValue());
            }

            row.createCell(8).setCellValue(taskStat.getMaxScore().doubleValue());
            row.createCell(9).setCellValue(taskStat.getCompletionRate());

            if (taskStat.getAveragePercentage() != null) {
                row.createCell(10).setCellValue(taskStat.getAveragePercentage());
            }

            // 设置数据样式
            for (int i = 0; i < 11; i++) {
                Cell cell = row.getCell(i);
                if (cell != null) {
                    cell.setCellStyle(dataStyle);
                } else {
                    // 如果单元格不存在，创建它并设置样式
                    row.createCell(i).setCellStyle(dataStyle);
                }
            }
        }

        // 自动调整列宽
        for (int i = 0; i < 11; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    /**
     * 创建信息行
     */
    private void createInfoRow(Sheet sheet, int rowNum, String label, String value, CellStyle style) {
        Row row = sheet.createRow(rowNum);
        Cell labelCell = row.createCell(0);
        labelCell.setCellValue(label);
        labelCell.setCellStyle(style);

        Cell valueCell = row.createCell(1);
        valueCell.setCellValue(value);
        valueCell.setCellStyle(style);
    }

    /**
     * 创建表头样式
     */
    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    /**
     * 创建标题样式
     */
    private CellStyle createTitleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    /**
     * 创建数据样式
     */
    private CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    /**
     * 创建百分比样式
     */
    private CellStyle createPercentageStyle(Workbook workbook) {
        CellStyle style = createDataStyle(workbook);
        DataFormat format = workbook.createDataFormat();
        style.setDataFormat(format.getFormat("0.0%"));
        return style;
    }

    // 个人学情报告生成方法
    private byte[] generatePersonalAnalysisExcel(PersonalAnalysisResponse response) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            // 创建概览工作表
            Sheet overviewSheet = workbook.createSheet("个人学情概览");

            // 标题
            Row titleRow = overviewSheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("个人学情报告");

            CellStyle titleStyle = createTitleStyle(workbook);
            titleCell.setCellStyle(titleStyle);

            // 学生信息
            int rowNum = 2;
            createInfoRow(overviewSheet, rowNum++, "学生ID", String.valueOf(response.getStudentId()), titleStyle);
            createInfoRow(overviewSheet, rowNum++, "学生姓名", response.getStudentName(), titleStyle);
            createInfoRow(overviewSheet, rowNum++, "生成时间", java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), titleStyle);

            // 学科表现
            rowNum += 1;
            Row subjectTitleRow = overviewSheet.createRow(rowNum++);
            Cell subjectTitleCell = subjectTitleRow.createCell(0);
            subjectTitleCell.setCellValue("学科表现");
            subjectTitleCell.setCellStyle(titleStyle);

            // 表头
            Row headerRow = overviewSheet.createRow(rowNum++);
            String[] headers = {"课程名称", "成绩", "等级"};
            CellStyle headerStyle = createHeaderStyle(workbook);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // 数据行
            for (PersonalAnalysisResponse.SubjectPerformance performance : response.getSubjectPerformances()) {
                Row row = overviewSheet.createRow(rowNum++);
                row.createCell(0).setCellValue(performance.getCourseName());
                row.createCell(1).setCellValue(performance.getScore());
                row.createCell(2).setCellValue(performance.getLevel());
            }

            // 文字分析
            rowNum += 1;
            Row analysisTitleRow = overviewSheet.createRow(rowNum++);
            Cell analysisTitleCell = analysisTitleRow.createCell(0);
            analysisTitleCell.setCellValue("文字分析");
            analysisTitleCell.setCellStyle(titleStyle);

            for (String analysis : response.getAnalysisText()) {
                Row row = overviewSheet.createRow(rowNum++);
                row.createCell(0).setCellValue(analysis);
            }

            // AI建议
            rowNum += 1;
            Row suggestionTitleRow = overviewSheet.createRow(rowNum++);
            Cell suggestionTitleCell = suggestionTitleRow.createCell(0);
            suggestionTitleCell.setCellValue("AI学习建议");
            suggestionTitleCell.setCellStyle(titleStyle);

            for (String suggestion : response.getAiSuggestions()) {
                Row row = overviewSheet.createRow(rowNum++);
                row.createCell(0).setCellValue(suggestion);
            }

            // 综合评价
            rowNum += 1;
            Row evaluationTitleRow = overviewSheet.createRow(rowNum++);
            Cell evaluationTitleCell = evaluationTitleRow.createCell(0);
            evaluationTitleCell.setCellValue("综合评价");
            evaluationTitleCell.setCellStyle(titleStyle);

            Row evaluationRow = overviewSheet.createRow(rowNum++);
            evaluationRow.createCell(0).setCellValue(response.getOverallEvaluation());

            // 自动调整列宽
            for (int i = 0; i < 3; i++) {
                overviewSheet.autoSizeColumn(i);
            }

            // 写入字节数组
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private byte[] generatePersonalAnalysisWord(PersonalAnalysisResponse response) throws IOException {
        try (XWPFDocument document = new XWPFDocument()) {
            // 标题
            XWPFParagraph titleParagraph = document.createParagraph();
            titleParagraph.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun titleRun = titleParagraph.createRun();
            titleRun.setText("个人学情报告");
            titleRun.setBold(true);
            titleRun.setFontSize(16);

            // 学生信息
            document.createParagraph().createRun().setText(""); // 空行
            XWPFParagraph infoParagraph = document.createParagraph();
            XWPFRun infoRun = infoParagraph.createRun();
            infoRun.setText("学生ID: " + response.getStudentId());
            infoRun.addBreak();
            infoRun.setText("学生姓名: " + response.getStudentName());
            infoRun.addBreak();
            infoRun.setText("生成时间: " + java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

            // 学科表现
            document.createParagraph().createRun().setText(""); // 空行
            XWPFParagraph subjectTitleParagraph = document.createParagraph();
            XWPFRun subjectTitleRun = subjectTitleParagraph.createRun();
            subjectTitleRun.setText("学科表现");
            subjectTitleRun.setBold(true);

            // 创建表格
            XWPFTable table = document.createTable(response.getSubjectPerformances().size() + 1, 3);

            // 表头
            XWPFTableRow headerRow = table.getRow(0);
            headerRow.getCell(0).setText("课程名称");
            headerRow.getCell(1).setText("成绩");
            headerRow.getCell(2).setText("等级");

            // 数据行
            for (int i = 0; i < response.getSubjectPerformances().size(); i++) {
                PersonalAnalysisResponse.SubjectPerformance performance = response.getSubjectPerformances().get(i);
                XWPFTableRow row = table.getRow(i + 1);
                row.getCell(0).setText(performance.getCourseName());
                row.getCell(1).setText(String.valueOf(performance.getScore()));
                row.getCell(2).setText(performance.getLevel());
            }

            // 文字分析
            document.createParagraph().createRun().setText(""); // 空行
            XWPFParagraph analysisTitleParagraph = document.createParagraph();
            XWPFRun analysisTitleRun = analysisTitleParagraph.createRun();
            analysisTitleRun.setText("文字分析");
            analysisTitleRun.setBold(true);

            for (String analysis : response.getAnalysisText()) {
                XWPFParagraph analysisParagraph = document.createParagraph();
                analysisParagraph.setIndentationLeft(200);
                XWPFRun analysisRun = analysisParagraph.createRun();
                analysisRun.setText(analysis);
            }

            // AI建议
            document.createParagraph().createRun().setText(""); // 空行
            XWPFParagraph suggestionTitleParagraph = document.createParagraph();
            XWPFRun suggestionTitleRun = suggestionTitleParagraph.createRun();
            suggestionTitleRun.setText("AI学习建议");
            suggestionTitleRun.setBold(true);

            for (String suggestion : response.getAiSuggestions()) {
                XWPFParagraph suggestionParagraph = document.createParagraph();
                suggestionParagraph.setIndentationLeft(200);
                XWPFRun suggestionRun = suggestionParagraph.createRun();
                suggestionRun.setText(suggestion);
            }

            // 综合评价
            document.createParagraph().createRun().setText(""); // 空行
            XWPFParagraph evaluationTitleParagraph = document.createParagraph();
            XWPFRun evaluationTitleRun = evaluationTitleParagraph.createRun();
            evaluationTitleRun.setText("综合评价");
            evaluationTitleRun.setBold(true);

            XWPFParagraph evaluationParagraph = document.createParagraph();
            evaluationParagraph.setIndentationLeft(200);
            XWPFRun evaluationRun = evaluationParagraph.createRun();
            evaluationRun.setText(response.getOverallEvaluation());

            // 写入字节数组
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.write(out);
            return out.toByteArray();
        }
    }

    // 班级知识点掌握报告生成方法
    private byte[] generateKnowledgePointExcel(Object heatmapResponse) throws IOException {
        // 这里简化实现，实际应该根据heatmapResponse生成Excel
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("班级知识点掌握情况");

            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("班级知识点掌握情况报告");

            CellStyle titleStyle = createTitleStyle(workbook);
            titleCell.setCellStyle(titleStyle);

            // 写入字节数组
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private byte[] generateKnowledgePointWord(Object heatmapResponse) throws IOException {
        // 这里简化实现，实际应该根据heatmapResponse生成Word
        try (XWPFDocument document = new XWPFDocument()) {
            XWPFParagraph titleParagraph = document.createParagraph();
            titleParagraph.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun titleRun = titleParagraph.createRun();
            titleRun.setText("班级知识点掌握情况报告");
            titleRun.setBold(true);
            titleRun.setFontSize(16);

            // 写入字节数组
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.write(out);
            return out.toByteArray();
        }
    }

    // 教学复盘表生成方法
    private byte[] generateTeachingReviewExcel(TeachingReviewResponse response) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            // 创建工作表
            Sheet sheet = workbook.createSheet("教学复盘表");

            // 创建标题行
            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("教学复盘表 - " + response.getCourseName());
            // 合并单元格作为标题
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 5));
            
            // 设置标题样式
            CellStyle titleStyle = workbook.createCellStyle();
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleCell.setCellStyle(titleStyle);

            // 生成时间
            Row timeRow = sheet.createRow(1);
            Cell timeCell = timeRow.createCell(0);
            timeCell.setCellValue("生成时间: " + response.getGeneratedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(1, 1, 0, 5));

            int rowNum = 3;

            // 班级整体表现
            Row performanceTitleRow = sheet.createRow(rowNum++);
            Cell performanceTitleCell = performanceTitleRow.createCell(0);
            performanceTitleCell.setCellValue("班级整体表现");
            CellStyle sectionStyle = workbook.createCellStyle();
            Font sectionFont = workbook.createFont();
            sectionFont.setBold(true);
            sectionStyle.setFont(sectionFont);
            performanceTitleCell.setCellStyle(sectionStyle);
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowNum-1, rowNum-1, 0, 5));

            TeachingReviewResponse.ClassPerformance perf = response.getClassPerformance();
            if (perf != null) {
                Row perfRow1 = sheet.createRow(rowNum++);
                perfRow1.createCell(0).setCellValue("班级平均分: " + (perf.getClassAverage() != null ? perf.getClassAverage() : "N/A"));
                perfRow1.createCell(2).setCellValue("最高分: " + (perf.getHighestScore() != null ? perf.getHighestScore() : "N/A"));
                perfRow1.createCell(4).setCellValue("最低分: " + (perf.getLowestScore() != null ? perf.getLowestScore() : "N/A"));

                Row perfRow2 = sheet.createRow(rowNum++);
                perfRow2.createCell(0).setCellValue("总学生数: " + (perf.getTotalStudents() != null ? perf.getTotalStudents() : "N/A"));
                perfRow2.createCell(2).setCellValue("完成任务人数: " + (perf.getCompletedStudents() != null ? perf.getCompletedStudents() : "N/A"));
                perfRow2.createCell(4).setCellValue("完成率: " + String.format("%.2f%%", perf.getCompletionRate() != null ? perf.getCompletionRate() : 0.0));
            }

            rowNum++;

            // 班级薄弱知识点
            Row weakPointsTitleRow = sheet.createRow(rowNum++);
            Cell weakPointsTitleCell = weakPointsTitleRow.createCell(0);
            weakPointsTitleCell.setCellValue("班级薄弱知识点");
            weakPointsTitleCell.setCellStyle(sectionStyle);
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowNum-1, rowNum-1, 0, 5));

            if (response.getWeakKnowledgePoints() != null && !response.getWeakKnowledgePoints().isEmpty()) {
                Row weakPointsHeaderRow = sheet.createRow(rowNum++);
                weakPointsHeaderRow.createCell(0).setCellValue("知识点名称");
                weakPointsHeaderRow.createCell(1).setCellValue("平均掌握程度");
                weakPointsHeaderRow.createCell(2).setCellValue("错误率");
                weakPointsHeaderRow.createCell(3).setCellValue("错误人数");
                weakPointsHeaderRow.createCell(4).setCellValue("典型题型");

                for (TeachingReviewResponse.WeakKnowledgePoint point : response.getWeakKnowledgePoints()) {
                    Row pointRow = sheet.createRow(rowNum++);
                    pointRow.createCell(0).setCellValue(point.getKnowledgePointName() != null ? point.getKnowledgePointName() : "N/A");
                    pointRow.createCell(1).setCellValue(point.getAverageMasteryLevel() != null ? point.getAverageMasteryLevel().toString() : "N/A");
                    pointRow.createCell(2).setCellValue(point.getErrorRate() != null ? point.getErrorRate().toString() : "N/A");
                    pointRow.createCell(3).setCellValue(point.getErrorCount() != null ? point.getErrorCount().toString() : "N/A");
                    pointRow.createCell(4).setCellValue(point.getTypicalQuestionTypes() != null ? point.getTypicalQuestionTypes() : "N/A");
                }
            } else {
                Row noDataRow = sheet.createRow(rowNum++);
                noDataRow.createCell(0).setCellValue("暂无数据");
                sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowNum-1, rowNum-1, 0, 5));
            }

            rowNum++;

            // 学生分层情况
            Row layersTitleRow = sheet.createRow(rowNum++);
            Cell layersTitleCell = layersTitleRow.createCell(0);
            layersTitleCell.setCellValue("学生分层情况");
            layersTitleCell.setCellStyle(sectionStyle);
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowNum-1, rowNum-1, 0, 5));

            if (response.getStudentLayers() != null && !response.getStudentLayers().isEmpty()) {
                Row layersHeaderRow = sheet.createRow(rowNum++);
                layersHeaderRow.createCell(0).setCellValue("层级名称");
                layersHeaderRow.createCell(1).setCellValue("学生人数");
                layersHeaderRow.createCell(2).setCellValue("占比");
                layersHeaderRow.createCell(3).setCellValue("平均分");
                layersHeaderRow.createCell(4).setCellValue("特点");

                for (TeachingReviewResponse.StudentLayer layer : response.getStudentLayers()) {
                    Row layerRow = sheet.createRow(rowNum++);
                    layerRow.createCell(0).setCellValue(layer.getLayerName() != null ? layer.getLayerName() : "N/A");
                    layerRow.createCell(1).setCellValue(layer.getStudentCount() != null ? layer.getStudentCount().toString() : "N/A");
                    layerRow.createCell(2).setCellValue(layer.getPercentage() != null ? String.format("%.2f%%", layer.getPercentage()) : "N/A");
                    layerRow.createCell(3).setCellValue(layer.getAverageScore() != null ? layer.getAverageScore().toString() : "N/A");
                    
                    // 特点可能有多个，用逗号连接
                    if (layer.getCharacteristics() != null) {
                        StringBuilder characteristics = new StringBuilder();
                        for (String characteristic : layer.getCharacteristics()) {
                            if (characteristics.length() > 0) {
                                characteristics.append(", ");
                            }
                            characteristics.append(characteristic);
                        }
                        layerRow.createCell(4).setCellValue(characteristics.toString());
                    } else {
                        layerRow.createCell(4).setCellValue("N/A");
                    }
                }
            } else {
                Row noDataRow = sheet.createRow(rowNum++);
                noDataRow.createCell(0).setCellValue("暂无数据");
                sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowNum-1, rowNum-1, 0, 5));
            }

            rowNum++;

            // 教学建议
            Row suggestionsTitleRow = sheet.createRow(rowNum++);
            Cell suggestionsTitleCell = suggestionsTitleRow.createCell(0);
            suggestionsTitleCell.setCellValue("教学建议");
            suggestionsTitleCell.setCellStyle(sectionStyle);
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowNum-1, rowNum-1, 0, 5));

            if (response.getTeachingSuggestions() != null && !response.getTeachingSuggestions().isEmpty()) {
                Row suggestionsHeaderRow = sheet.createRow(rowNum++);
                suggestionsHeaderRow.createCell(0).setCellValue("建议类别");
                suggestionsHeaderRow.createCell(1).setCellValue("具体建议");
                suggestionsHeaderRow.createCell(2).setCellValue("优先级");

                for (TeachingReviewResponse.TeachingSuggestion suggestion : response.getTeachingSuggestions()) {
                    Row suggestionRow = sheet.createRow(rowNum++);
                    suggestionRow.createCell(0).setCellValue(suggestion.getCategory() != null ? suggestion.getCategory() : "N/A");
                    suggestionRow.createCell(1).setCellValue(suggestion.getSuggestion() != null ? suggestion.getSuggestion() : "N/A");
                    suggestionRow.createCell(2).setCellValue(suggestion.getPriority() != null ? suggestion.getPriority() : "N/A");
                }
            } else {
                Row noDataRow = sheet.createRow(rowNum++);
                noDataRow.createCell(0).setCellValue("暂无数据");
                sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(rowNum-1, rowNum-1, 0, 5));
            }

            // 自动调整列宽
            for (int i = 0; i < 6; i++) {
                sheet.autoSizeColumn(i);
            }

            // 写入字节数组
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private byte[] generateTeachingReviewWord(TeachingReviewResponse response) throws IOException {
        try (XWPFDocument document = new XWPFDocument()) {
            // 标题
            XWPFParagraph titleParagraph = document.createParagraph();
            titleParagraph.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun titleRun = titleParagraph.createRun();
            titleRun.setText("教学复盘表 - " + response.getCourseName());
            titleRun.setBold(true);
            titleRun.setFontSize(16);

            // 生成时间
            XWPFParagraph timeParagraph = document.createParagraph();
            timeParagraph.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun timeRun = timeParagraph.createRun();
            timeRun.setText("生成时间: " + response.getGeneratedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            timeRun.addBreak();

            // 班级整体表现
            XWPFParagraph performanceTitleParagraph = document.createParagraph();
            XWPFRun performanceTitleRun = performanceTitleParagraph.createRun();
            performanceTitleRun.setText("班级整体表现");
            performanceTitleRun.setBold(true);

            TeachingReviewResponse.ClassPerformance perf = response.getClassPerformance();
            if (perf != null) {
                XWPFParagraph perfParagraph = document.createParagraph();
                XWPFRun perfRun = perfParagraph.createRun();
                perfRun.setText("班级平均分: " + (perf.getClassAverage() != null ? perf.getClassAverage().toString() : "N/A"));
                perfRun.addBreak();
                perfRun.setText("最高分: " + (perf.getHighestScore() != null ? perf.getHighestScore().toString() : "N/A"));
                perfRun.addBreak();
                perfRun.setText("最低分: " + (perf.getLowestScore() != null ? perf.getLowestScore().toString() : "N/A"));
                perfRun.addBreak();
                perfRun.addBreak();
                perfRun.setText("总学生数: " + (perf.getTotalStudents() != null ? perf.getTotalStudents().toString() : "N/A"));
                perfRun.addBreak();
                perfRun.setText("完成任务人数: " + (perf.getCompletedStudents() != null ? perf.getCompletedStudents().toString() : "N/A"));
                perfRun.addBreak();
                perfRun.setText("完成率: " + String.format("%.2f%%", perf.getCompletionRate() != null ? perf.getCompletionRate() : 0.0));
            }

            // 班级薄弱知识点
            document.createParagraph().createRun().setText(""); // 空行
            XWPFParagraph weakPointsTitleParagraph = document.createParagraph();
            XWPFRun weakPointsTitleRun = weakPointsTitleParagraph.createRun();
            weakPointsTitleRun.setText("班级薄弱知识点");
            weakPointsTitleRun.setBold(true);

            if (response.getWeakKnowledgePoints() != null && !response.getWeakKnowledgePoints().isEmpty()) {
                // 创建表格
                XWPFTable weakPointsTable = document.createTable(response.getWeakKnowledgePoints().size() + 1, 5);

                // 表头
                XWPFTableRow headerRow = weakPointsTable.getRow(0);
                headerRow.getCell(0).setText("知识点名称");
                headerRow.getCell(1).setText("平均掌握程度");
                headerRow.getCell(2).setText("错误率");
                headerRow.getCell(3).setText("错误人数");
                headerRow.getCell(4).setText("典型题型");

                // 数据行
                for (int i = 0; i < response.getWeakKnowledgePoints().size(); i++) {
                    TeachingReviewResponse.WeakKnowledgePoint point = response.getWeakKnowledgePoints().get(i);
                    XWPFTableRow row = weakPointsTable.getRow(i + 1);
                    row.getCell(0).setText(point.getKnowledgePointName() != null ? point.getKnowledgePointName() : "N/A");
                    row.getCell(1).setText(point.getAverageMasteryLevel() != null ? point.getAverageMasteryLevel().toString() : "N/A");
                    row.getCell(2).setText(point.getErrorRate() != null ? point.getErrorRate().toString() : "N/A");
                    row.getCell(3).setText(point.getErrorCount() != null ? point.getErrorCount().toString() : "N/A");
                    row.getCell(4).setText(point.getTypicalQuestionTypes() != null ? point.getTypicalQuestionTypes() : "N/A");
                }
            } else {
                XWPFParagraph noDataParagraph = document.createParagraph();
                noDataParagraph.createRun().setText("暂无数据");
            }

            // 学生分层情况
            document.createParagraph().createRun().setText(""); // 空行
            XWPFParagraph layersTitleParagraph = document.createParagraph();
            XWPFRun layersTitleRun = layersTitleParagraph.createRun();
            layersTitleRun.setText("学生分层情况");
            layersTitleRun.setBold(true);

            if (response.getStudentLayers() != null && !response.getStudentLayers().isEmpty()) {
                // 创建表格
                XWPFTable layersTable = document.createTable(response.getStudentLayers().size() + 1, 5);

                // 表头
                XWPFTableRow layerHeaderRow = layersTable.getRow(0);
                layerHeaderRow.getCell(0).setText("层级名称");
                layerHeaderRow.getCell(1).setText("学生人数");
                layerHeaderRow.getCell(2).setText("占比");
                layerHeaderRow.getCell(3).setText("平均分");
                layerHeaderRow.getCell(4).setText("特点");

                // 数据行
                for (int i = 0; i < response.getStudentLayers().size(); i++) {
                    TeachingReviewResponse.StudentLayer layer = response.getStudentLayers().get(i);
                    XWPFTableRow row = layersTable.getRow(i + 1);
                    row.getCell(0).setText(layer.getLayerName() != null ? layer.getLayerName() : "N/A");
                    row.getCell(1).setText(layer.getStudentCount() != null ? layer.getStudentCount().toString() : "N/A");
                    row.getCell(2).setText(layer.getPercentage() != null ? String.format("%.2f%%", layer.getPercentage()) : "N/A");
                    row.getCell(3).setText(layer.getAverageScore() != null ? layer.getAverageScore().toString() : "N/A");
                    
                    // 特点可能有多个，用逗号连接
                    if (layer.getCharacteristics() != null) {
                        StringBuilder characteristics = new StringBuilder();
                        for (String characteristic : layer.getCharacteristics()) {
                            if (characteristics.length() > 0) {
                                characteristics.append(", ");
                            }
                            characteristics.append(characteristic);
                        }
                        row.getCell(4).setText(characteristics.toString());
                    } else {
                        row.getCell(4).setText("N/A");
                    }
                }
            } else {
                XWPFParagraph noDataParagraph = document.createParagraph();
                noDataParagraph.createRun().setText("暂无数据");
            }

            // 教学建议
            document.createParagraph().createRun().setText(""); // 空行
            XWPFParagraph suggestionsTitleParagraph = document.createParagraph();
            XWPFRun suggestionsTitleRun = suggestionsTitleParagraph.createRun();
            suggestionsTitleRun.setText("教学建议");
            suggestionsTitleRun.setBold(true);

            if (response.getTeachingSuggestions() != null && !response.getTeachingSuggestions().isEmpty()) {
                // 创建表格
                XWPFTable suggestionsTable = document.createTable(response.getTeachingSuggestions().size() + 1, 3);

                // 表头
                XWPFTableRow suggestionHeaderRow = suggestionsTable.getRow(0);
                suggestionHeaderRow.getCell(0).setText("建议类别");
                suggestionHeaderRow.getCell(1).setText("具体建议");
                suggestionHeaderRow.getCell(2).setText("优先级");

                // 数据行
                for (int i = 0; i < response.getTeachingSuggestions().size(); i++) {
                    TeachingReviewResponse.TeachingSuggestion suggestion = response.getTeachingSuggestions().get(i);
                    XWPFTableRow row = suggestionsTable.getRow(i + 1);
                    row.getCell(0).setText(suggestion.getCategory() != null ? suggestion.getCategory() : "N/A");
                    row.getCell(1).setText(suggestion.getSuggestion() != null ? suggestion.getSuggestion() : "N/A");
                    row.getCell(2).setText(suggestion.getPriority() != null ? suggestion.getPriority() : "N/A");
                }
            } else {
                XWPFParagraph noDataParagraph = document.createParagraph();
                noDataParagraph.createRun().setText("暂无数据");
            }

            // 写入字节数组
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.write(out);
            return out.toByteArray();
        }
    }
}