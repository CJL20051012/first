package com.financial.assistant.provider.real;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.entity.FinancialReport;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.mapper.FinancialReportMapper;
import com.financial.assistant.mapper.StockBasicMapper;
import com.financial.assistant.provider.AIContentProvider;
import java.util.Locale;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.data.mode", havingValue = "real")
public class TemplateAIContentProvider implements AIContentProvider {

  private final StockBasicMapper stockBasicMapper;
  private final FinancialReportMapper financialReportMapper;

  public TemplateAIContentProvider(
      StockBasicMapper stockBasicMapper, FinancialReportMapper financialReportMapper) {
    this.stockBasicMapper = stockBasicMapper;
    this.financialReportMapper = financialReportMapper;
  }

  @Override
  public String getInterpretation(String stockCode, Integer year) {
    StockBasic stock = getStock(stockCode);
    FinancialReport report = getReport(stockCode, year);
    return String.format(
        Locale.ROOT,
        "%s %d 年财报显示，公司%s，%s，%s，整体财务质量%s。",
        stock.getName(),
        report.getYear(),
        revenueView(report.getYoyRevenue()),
        profitabilityView(report.getRoe(), report.getGrossMargin()),
        cashflowView(report.getOperatingCashFlow(), report.getNetProfit()),
        overallView(report));
  }

  @Override
  public String getCompareAnalysis(String codeA, String codeB) {
    StockBasic stockA = getStock(codeA);
    StockBasic stockB = getStock(codeB);
    FinancialReport reportA = getLatestReport(codeA);
    FinancialReport reportB = getLatestReport(codeB);

    String strongerGrowth =
        defaultNumber(reportA.getYoyRevenue()) >= defaultNumber(reportB.getYoyRevenue())
            ? stockA.getName()
            : stockB.getName();
    String strongerProfitability =
        defaultNumber(reportA.getRoe()) >= defaultNumber(reportB.getRoe())
            ? stockA.getName()
            : stockB.getName();
    String strongerCash =
        defaultNumber(reportA.getOperatingCashFlow()) >= defaultNumber(reportB.getOperatingCashFlow())
            ? stockA.getName()
            : stockB.getName();

    return String.format(
        Locale.ROOT,
        "%s 与 %s 的最新年报对比中，成长性更强的是 %s，盈利质量更优的是 %s，现金流韧性更好的是 %s。建议结合估值与行业景气度综合判断。",
        stockA.getName(),
        stockB.getName(),
        strongerGrowth,
        strongerProfitability,
        strongerCash);
  }

  private StockBasic getStock(String code) {
    StockBasic stock =
        stockBasicMapper.selectOne(
            new LambdaQueryWrapper<StockBasic>().eq(StockBasic::getCode, code).last("LIMIT 1"));
    if (stock == null) {
      throw new BusinessException(404, ErrorKeys.NOT_FOUND, "Stock not found: " + code);
    }
    return stock;
  }

  private FinancialReport getReport(String code, Integer year) {
    FinancialReport report =
        financialReportMapper.selectOne(
            new LambdaQueryWrapper<FinancialReport>()
                .eq(FinancialReport::getCode, code)
                .eq(FinancialReport::getYear, year)
                .last("LIMIT 1"));
    if (report != null) {
      return report;
    }
    return getLatestReport(code);
  }

  private FinancialReport getLatestReport(String code) {
    FinancialReport report =
        financialReportMapper.selectOne(
            new LambdaQueryWrapper<FinancialReport>()
                .eq(FinancialReport::getCode, code)
                .orderByDesc(FinancialReport::getYear)
                .last("LIMIT 1"));
    if (report == null) {
      throw new BusinessException(404, ErrorKeys.DATA_UNAVAILABLE, "No financial report found for " + code);
    }
    return report;
  }

  private String revenueView(Double yoyRevenue) {
    double value = defaultNumber(yoyRevenue);
    if (value >= 0.15D) {
      return "营收保持较快增长";
    }
    if (value >= 0.05D) {
      return "营收维持稳健增长";
    }
    if (value >= 0D) {
      return "营收增速有所放缓";
    }
    return "营收承压";
  }

  private String profitabilityView(Double roe, Double grossMargin) {
    if (defaultNumber(roe) >= 0.2D && defaultNumber(grossMargin) >= 0.3D) {
      return "盈利能力处于较强区间";
    }
    if (defaultNumber(roe) >= 0.1D) {
      return "盈利能力整体稳定";
    }
    return "盈利能力仍需继续改善";
  }

  private String cashflowView(Double cashflow, Double netProfit) {
    if (defaultNumber(cashflow) >= defaultNumber(netProfit)) {
      return "经营现金流能够覆盖净利润";
    }
    if (defaultNumber(cashflow) > 0D) {
      return "经营现金流为正但覆盖度一般";
    }
    return "经营现金流偏弱";
  }

  private String overallView(FinancialReport report) {
    if (defaultNumber(report.getRoe()) >= 0.18D
        && defaultNumber(report.getYoyRevenue()) >= 0.08D
        && defaultNumber(report.getOperatingCashFlow()) > 0D) {
      return "较优";
    }
    if (defaultNumber(report.getOperatingCashFlow()) > 0D) {
      return "中性偏稳";
    }
    return "一般";
  }

  private double defaultNumber(Double value) {
    return value == null ? 0D : value;
  }
}
