package com.financial.assistant.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.financial.assistant.entity.FinancialReport;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.mapper.FinancialReportMapper;
import com.financial.assistant.mapper.StockBasicMapper;
import com.financial.assistant.provider.real.TemplateAIContentProvider;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

class TemplateAIContentProviderTest {

  @Mock private StockBasicMapper stockBasicMapper;
  @Mock private FinancialReportMapper financialReportMapper;

  private TemplateAIContentProvider provider;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);
    provider = new TemplateAIContentProvider(stockBasicMapper, financialReportMapper);
  }

  @Test
  void buildsSingleStockInterpretationFromFinancialSignals() {
    when(stockBasicMapper.selectOne(org.mockito.ArgumentMatchers.<LambdaQueryWrapper<StockBasic>>any()))
        .thenReturn(stock("600519", "贵州茅台"));
    when(financialReportMapper.selectOne(org.mockito.ArgumentMatchers.<LambdaQueryWrapper<FinancialReport>>any()))
        .thenReturn(report("600519", 2024, 0.2, 0.32, 760D, 720D));

    String content = provider.getInterpretation("600519", 2024);

    assertThat(content).contains("贵州茅台");
    assertThat(content).contains("2024");
    assertThat(content).contains("整体财务质量");
  }

  @Test
  void comparesTwoStocksUsingRelativeStrength() {
    when(stockBasicMapper.selectOne(org.mockito.ArgumentMatchers.<LambdaQueryWrapper<StockBasic>>any()))
        .thenReturn(stock("600519", "贵州茅台"))
        .thenReturn(stock("000858", "五粮液"));
    when(financialReportMapper.selectOne(org.mockito.ArgumentMatchers.<LambdaQueryWrapper<FinancialReport>>any()))
        .thenReturn(report("600519", 2024, 0.2, 0.32, 760D, 720D))
        .thenReturn(report("000858", 2024, 0.12, 0.24, 280D, 260D));

    String content = provider.getCompareAnalysis("600519", "000858", 2024);

    assertThat(content).contains("贵州茅台");
    assertThat(content).contains("五粮液");
    assertThat(content).contains("谁更强");
  }

  private StockBasic stock(String code, String name) {
    StockBasic stock = new StockBasic();
    stock.setCode(code);
    stock.setName(name);
    return stock;
  }

  private FinancialReport report(
      String code,
      Integer year,
      double yoyRevenue,
      double roe,
      double operatingCashFlow,
      double netProfit) {
    FinancialReport report = new FinancialReport();
    report.setCode(code);
    report.setYear(year);
    report.setReportDate(LocalDate.of(year, 12, 31));
    report.setYoyRevenue(yoyRevenue);
    report.setYoyNetProfit(0.15);
    report.setRoe(roe);
    report.setGrossMargin(0.8);
    report.setOperatingCashFlow(operatingCashFlow);
    report.setNetProfit(netProfit);
    return report;
  }
}
