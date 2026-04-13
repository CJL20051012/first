package com.financial.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.financial.assistant.dto.CompareDataVO;
import com.financial.assistant.dto.ContentResponse;
import com.financial.assistant.dto.RadarDataVO;
import com.financial.assistant.provider.mock.MockAIContentProvider;
import com.financial.assistant.provider.mock.MockCompareDataProvider;
import com.financial.assistant.service.impl.CompareServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CompareServicePropertyTest {

  private CompareServiceImpl compareService;

  @BeforeEach
  void setUp() {
    compareService =
        new CompareServiceImpl(new MockCompareDataProvider(), new MockAIContentProvider());
  }

  @Test
  void compareDataContainsTwoCompanies() {
    CompareDataVO data = compareService.getCompareData("600519", "000858", null);

    assertThat(data.getCompanyAData()).isNotNull();
    assertThat(data.getCompanyBData()).isNotNull();
    assertThat(data.getCompanyAData().getRevenue()).isGreaterThan(0);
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
}
