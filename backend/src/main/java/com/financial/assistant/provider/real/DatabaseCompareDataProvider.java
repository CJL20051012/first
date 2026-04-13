package com.financial.assistant.provider.real;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.dto.CompanyFinancialMetrics;
import com.financial.assistant.entity.FinancialReport;
import com.financial.assistant.mapper.FinancialReportMapper;
import com.financial.assistant.provider.CompareDataProvider;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.data.mode", havingValue = "real")
public class DatabaseCompareDataProvider implements CompareDataProvider {

  private static final List<String> RADAR_DIMENSIONS =
      List.of("盈利能力", "偿债能力", "运营能力", "成长能力", "现金流");

  private final FinancialReportMapper financialReportMapper;

  public DatabaseCompareDataProvider(FinancialReportMapper financialReportMapper) {
    this.financialReportMapper = financialReportMapper;
  }

  @Override
  public CompanyFinancialMetrics getMetrics(String code, Integer year) {
    FinancialReport report = getReport(code, year);
    return new CompanyFinancialMetrics(
        defaultNumber(report.getRevenue()),
        defaultNumber(report.getNetProfit()),
        defaultNumber(report.getRoe()),
        defaultNumber(report.getDebtRatio()),
        defaultNumber(report.getYoyRevenue()),
        defaultNumber(report.getYoyNetProfit()));
  }

  @Override
  public List<Double> getRadarScores(String code, Integer year) {
    FinancialReport report = getReport(code, year);
    double profitability =
        clamp(((defaultNumber(report.getGrossMargin()) + defaultNumber(report.getRoe())) / 2D) * 100D);
    double solvency = clamp((1D - defaultNumber(report.getDebtRatio())) * 100D);
    double operation =
        clamp(cashCoverageScore(report) * 0.4D + growthScaleScore(report.getRevenue()) * 0.6D);
    double growth =
        clamp((defaultNumber(report.getYoyRevenue()) + defaultNumber(report.getYoyNetProfit())) * 50D + 50D);
    double cashflow = clamp(cashCoverageScore(report));
    return List.of(profitability, solvency, operation, growth, cashflow);
  }

  @Override
  public List<String> getRadarDimensions() {
    return RADAR_DIMENSIONS;
  }

  public CompanyFinancialMetrics getMetrics(String code) {
    return getMetrics(code, null);
  }

  public List<Double> getRadarScores(String code) {
    return getRadarScores(code, null);
  }

  private FinancialReport getReport(String code, Integer year) {
    if (year != null) {
      FinancialReport byYear =
          financialReportMapper.selectOne(
              new LambdaQueryWrapper<FinancialReport>()
                  .eq(FinancialReport::getCode, code)
                  .eq(FinancialReport::getYear, year)
                  .last("LIMIT 1"));
      if (byYear != null) {
        return byYear;
      }
    }
    FinancialReport latest =
        financialReportMapper.selectOne(
            new LambdaQueryWrapper<FinancialReport>()
                .eq(FinancialReport::getCode, code)
                .orderByDesc(FinancialReport::getYear)
                .last("LIMIT 1"));
    if (latest == null) {
      throw new BusinessException(
          404, ErrorKeys.DATA_UNAVAILABLE, "No financial report found for " + code);
    }
    return latest;
  }

  private double cashCoverageScore(FinancialReport report) {
    double netProfit = Math.max(defaultNumber(report.getNetProfit()), 1D);
    return clamp(defaultNumber(report.getOperatingCashFlow()) / netProfit * 100D);
  }

  private double growthScaleScore(Double revenue) {
    if (revenue == null || revenue <= 0) {
      return 0D;
    }
    return clamp(Math.log10(revenue + 1D) * 22D);
  }

  private double clamp(double score) {
    return Math.max(0D, Math.min(100D, score));
  }

  private double defaultNumber(Double value) {
    return value == null ? 0D : value;
  }
}
