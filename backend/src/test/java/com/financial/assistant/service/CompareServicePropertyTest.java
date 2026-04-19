package com.financial.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.financial.assistant.dto.CompareDataVO;
import com.financial.assistant.dto.ContentResponse;
import com.financial.assistant.dto.RadarDataVO;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.provider.mock.MockAIContentProvider;
import com.financial.assistant.provider.mock.MockCompareDataProvider;
import com.financial.assistant.service.impl.CompareServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

class CompareServicePropertyTest {

  @Mock private StockService stockService;

  private CompareServiceImpl compareService;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);

    StockBasic stockA = new StockBasic();
    stockA.setCode("600519");
    stockA.setName("Moutai");
    stockA.setIndustry("Liquor");

    StockBasic stockB = new StockBasic();
    stockB.setCode("000858");
    stockB.setName("Wuliangye");
    stockB.setIndustry("Liquor");

    when(stockService.getStockDetail("600519")).thenReturn(stockA);
    when(stockService.getStockDetail("000858")).thenReturn(stockB);

    compareService =
        new CompareServiceImpl(
            new MockCompareDataProvider(), new MockAIContentProvider(), stockService);
  }

  @Test
  void compareDataContainsTwoCompanies() {
    CompareDataVO data = compareService.getCompareData("600519", "000858", null);

    assertThat(data.getCompanyAData()).isNotNull();
    assertThat(data.getCompanyBData()).isNotNull();
    assertThat(data.getCompanyAData().getRevenue()).isGreaterThan(0);
    assertThat(data.getBenchmarkName()).contains("Benchmark");
  }

  @Test
  void radarDataContainsFiveDimensions() {
    RadarDataVO radarData = compareService.getRadarData("600519", "000858", null);

    assertThat(radarData.getDimensions()).hasSize(5);
    assertThat(radarData.getCompanyA()).hasSize(5);
    assertThat(radarData.getCompanyB()).hasSize(5);
  }

  @Test
  void aiAnalysisUsesUnifiedContentField() {
    ContentResponse response = compareService.getAICompareAnalysis("600519", "000858", null);

    assertThat(response.getContent()).isNotBlank();
  }

  @Test
  void detailedReportReturnsStructuredMarkdownContent() {
    ContentResponse response = compareService.getDetailedCompareReport("600519", "000858", 2024);

    assertThat(response.getContent())
        .contains("## \u4e00\u3001\u6267\u884c\u6458\u8981")
        .contains("## \u4e09\u3001\u6838\u5fc3\u8d22\u52a1\u6307\u6807\u9010\u9879\u5bf9\u7167")
        .contains("## \u516d\u3001\u9002\u7528\u573a\u666f\u4e0e\u540e\u7eed\u8ddf\u8e2a");
  }
}
