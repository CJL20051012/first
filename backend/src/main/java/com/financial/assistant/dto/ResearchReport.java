package com.financial.assistant.dto;

import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ResearchReport {

  private String summary;

  private String companyProfile;

  private String financialHighlights;

  private String growthAnalysis;

  private String cashflowAnalysis;

  private String riskSignals;

  private String aiConclusion;

  private List<Map<String, String>> aiAnalysisBlocks;

  private Map<String, Object> factorScorecard;

  private List<String> dataQualityWarnings;

  public ResearchReport(
      String summary,
      String companyProfile,
      String financialHighlights,
      String growthAnalysis,
      String cashflowAnalysis,
      String riskSignals,
      String aiConclusion) {
    this.summary = summary;
    this.companyProfile = companyProfile;
    this.financialHighlights = financialHighlights;
    this.growthAnalysis = growthAnalysis;
    this.cashflowAnalysis = cashflowAnalysis;
    this.riskSignals = riskSignals;
    this.aiConclusion = aiConclusion;
  }

  public ResearchReport(
      String summary,
      String companyProfile,
      String financialHighlights,
      String growthAnalysis,
      String cashflowAnalysis,
      String riskSignals,
      String aiConclusion,
      List<Map<String, String>> aiAnalysisBlocks,
      Map<String, Object> factorScorecard,
      List<String> dataQualityWarnings) {
    this(
        summary,
        companyProfile,
        financialHighlights,
        growthAnalysis,
        cashflowAnalysis,
        riskSignals,
        aiConclusion);
    this.aiAnalysisBlocks = aiAnalysisBlocks;
    this.factorScorecard = factorScorecard;
    this.dataQualityWarnings = dataQualityWarnings;
  }
}
