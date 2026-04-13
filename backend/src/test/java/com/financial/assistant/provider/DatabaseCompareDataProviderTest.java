package com.financial.assistant.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.financial.assistant.dto.CompanyFinancialMetrics;
import com.financial.assistant.entity.FinancialReport;
import com.financial.assistant.mapper.FinancialReportMapper;
import com.financial.assistant.provider.real.DatabaseCompareDataProvider;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

class DatabaseCompareDataProviderTest {

  @Mock private FinancialReportMapper financialReportMapper;

  private DatabaseCompareDataProvider provider;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);
    provider = new DatabaseCompareDataProvider(financialReportMapper);
  }

  @Test
  void mapsLatestFinancialReportToMetrics() {
    when(financialReportMapper.selectOne(org.mockito.ArgumentMatchers.<LambdaQueryWrapper<FinancialReport>>any()))
        .thenReturn(sampleReport());

    CompanyFinancialMetrics metrics = provider.getMetrics("600519", null);

    assertThat(metrics.getRevenue()).isEqualTo(1505.6);
    assertThat(metrics.getNetProfit()).isEqualTo(747.3);
    assertThat(metrics.getRoe()).isEqualTo(0.312);
  }

  @Test
  void buildsBoundedRadarScores() {
    when(financialReportMapper.selectOne(org.mockito.ArgumentMatchers.<LambdaQueryWrapper<FinancialReport>>any()))
        .thenReturn(sampleReport());

    assertThat(provider.getRadarScores("600519", null))
        .allMatch(score -> score >= 0D && score <= 100D);
    assertThat(provider.getRadarDimensions()).containsExactly("盈利能力", "偿债能力", "运营能力", "成长能力", "现金流");
  }

  @Test
  void rejectsMissingFinancialReport() {
    when(financialReportMapper.selectOne(org.mockito.ArgumentMatchers.<LambdaQueryWrapper<FinancialReport>>any()))
        .thenReturn(null);

    assertThatThrownBy(() -> provider.getMetrics("999999", null)).isInstanceOf(RuntimeException.class);
  }

  private FinancialReport sampleReport() {
    FinancialReport report = new FinancialReport();
    report.setCode("600519");
    report.setYear(2024);
    report.setReportDate(LocalDate.of(2024, 12, 31));
    report.setRevenue(1505.6);
    report.setNetProfit(747.3);
    report.setGrossMargin(0.92);
    report.setRoe(0.312);
    report.setDebtRatio(0.228);
    report.setOperatingCashFlow(723.4);
    report.setYoyRevenue(0.18);
    report.setYoyNetProfit(0.191);
    return report;
  }
}
