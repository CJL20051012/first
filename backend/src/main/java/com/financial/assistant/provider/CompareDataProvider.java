package com.financial.assistant.provider;

import com.financial.assistant.dto.CompanyFinancialMetrics;
import java.util.List;

public interface CompareDataProvider {

  CompanyFinancialMetrics getMetrics(String code);

  List<Double> getRadarScores(String code);

  List<String> getRadarDimensions();
}
