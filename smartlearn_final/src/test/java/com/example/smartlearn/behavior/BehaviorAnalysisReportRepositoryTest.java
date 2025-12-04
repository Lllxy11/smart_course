package com.example.smartlearn.behavior;

import com.example.smartlearn.model.BehaviorAnalysisReport;
import com.example.smartlearn.repository.BehaviorAnalysisReportRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 测试 BehaviorAnalysisReportRepository
 */
@DataJpaTest
@EnableJpaRepositories(
        basePackages = "com.example.smartlearn.repository",
        includeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = BehaviorAnalysisReportRepository.class
        )
) public class BehaviorAnalysisReportRepositoryTest {

    @Autowired
    private BehaviorAnalysisReportRepository reportRepository;

    @Test
    void testSaveAndFindLatestReport() {
        // 创建报告对象
        BehaviorAnalysisReport report = new BehaviorAnalysisReport();
        report.setCourseId(1001L);
        report.setReport("测试报告内容");
        report.setCharts("{\"chart\":\"sample\"}");
        report.setCreatedTime(LocalDateTime.now());

        // 保存
        reportRepository.save(report);

        // 查询
        Optional<BehaviorAnalysisReport> latest = reportRepository.findTopByCourseIdOrderByCreatedTimeDesc(1001L);

        // 验证
        assertThat(latest).isPresent();
        assertThat(latest.get().getReport()).isEqualTo("测试报告内容");
        assertThat(latest.get().getCourseId()).isEqualTo(1001L);
    }
}