package com.financial.assistant.provider.mock;

import com.financial.assistant.dto.CompanyFinancialMetrics;
import com.financial.assistant.provider.CompareDataProvider;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
@ConditionalOnProperty(name = "app.data.mode", havingValue = "mock", matchIfMissing = true)
public class MockCompareDataProvider implements CompareDataProvider {

  private static final List<String> RADAR_DIMENSIONS =
      List.of("盈利能力", "偿债能力", "运营能力", "成长能力", "现金流");

  private static final Map<String, CompanyFinancialMetrics> METRICS = new LinkedHashMap<>();
  private static final Map<String, List<Double>> RADAR_SCORES = new LinkedHashMap<>();

  static {
    METRICS.put("600519", new CompanyFinancialMetrics(1505.6, 747.3, 0.312, 0.228, 0.180, 0.191));
    METRICS.put("000858", new CompanyFinancialMetrics(832.7, 302.1, 0.245, 0.312, 0.125, 0.138));
    METRICS.put("000333", new CompanyFinancialMetrics(3737.0, 337.0, 0.215, 0.645, 0.082, 0.065));
    METRICS.put("601318", new CompanyFinancialMetrics(9137.0, 856.0, 0.108, 0.892, 0.035, 0.042));
    METRICS.put("600036", new CompanyFinancialMetrics(3391.0, 1380.0, 0.165, 0.918, 0.068, 0.075));

    RADAR_SCORES.put("600519", List.of(95.0, 88.0, 82.0, 85.0, 90.0));
    RADAR_SCORES.put("000858", List.of(78.0, 72.0, 75.0, 70.0, 68.0));
    RADAR_SCORES.put("000333", List.of(72.0, 55.0, 80.0, 65.0, 70.0));
    RADAR_SCORES.put("601318", List.of(68.0, 45.0, 78.0, 60.0, 72.0));
    RADAR_SCORES.put("600036", List.of(75.0, 42.0, 82.0, 68.0, 78.0));
  }

  @Override
  public CompanyFinancialMetrics getMetrics(String code, Integer year) {
    return METRICS.getOrDefault(code, new CompanyFinancialMetrics(0, 0, 0, 0, 0, 0));
  }

  @Override
  public List<Double> getRadarScores(String code, Integer year) {
    return RADAR_SCORES.getOrDefault(code, List.of(50.0, 50.0, 50.0, 50.0, 50.0));
  }

  @Override
  public List<String> getRadarDimensions() {
    return RADAR_DIMENSIONS;
  }
}
