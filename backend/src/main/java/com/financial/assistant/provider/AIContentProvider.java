package com.financial.assistant.provider;

public interface AIContentProvider {

  String getInterpretation(String stockCode, Integer year);

  String getCompareAnalysis(String codeA, String codeB, Integer year);
}
