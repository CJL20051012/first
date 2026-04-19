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
import org.springframework.stereotype.Component;

@Component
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
    if (report == null) {
      return String.format(
          Locale.ROOT,
          "%s 当前仅有基础信息，暂无可用财报数据。请先关注行业景气度、业务结构和后续财报同步情况，现阶段不宜对盈利质量和现金流做过度推断。",
          stock.getName());
    }
    return String.format(
        Locale.ROOT,
        "%s %d 年报显示，公司%s，%s，%s，整体财务质量%s。",
        stock.getName(),
        report.getYear(),
        revenueView(report.getYoyRevenue()),
        profitabilityView(report.getRoe(), report.getGrossMargin()),
        cashflowView(report.getOperatingCashFlow(), report.getNetProfit()),
        overallView(report));
  }

  @Override
  public String getCompareAnalysis(String codeA, String codeB, Integer year) {
    StockBasic stockA = getStock(codeA);
    StockBasic stockB = getStock(codeB);
    FinancialReport reportA = getReport(codeA, year);
    FinancialReport reportB = getReport(codeB, year);
    if (reportA == null || reportB == null) {
      return String.format(
          Locale.ROOT,
          "%s 与 %s 的对比暂缺完整财报数据。当前更适合先核对两家公司最新财报是否已同步，再比较营收增长、ROE 与现金流表现。",
          stockA.getName(),
          stockB.getName());
    }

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
    String yearLabel = year == null ? "最新年度" : year + " 年";

    return String.format(
        Locale.ROOT,
        "%s对比中，%s 与 %s 的结论如下。谁更强：成长性更强的是 %s，盈利质量更优的是 %s，现金流韧性更好的是 %s。为什么：我们主要比较了营收增速、ROE 与经营现金流覆盖情况。适合什么场景：如果你偏好稳健经营，可优先跟踪盈利质量和现金流占优的一方；如果你看重弹性，可重点关注成长性更强的一方。",
        yearLabel,
        stockA.getName(),
        stockB.getName(),
        strongerGrowth,
        strongerProfitability,
        strongerCash);
  }

  public String getCompareAnalysis(String codeA, String codeB) {
    return getCompareAnalysis(codeA, codeB, null);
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
    return latest;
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
      return "经营现金流为正但覆盖程度一般";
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
