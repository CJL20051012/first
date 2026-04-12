package com.financial.assistant.provider.mock;

import com.financial.assistant.provider.AIContentProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
@ConditionalOnProperty(name = "app.data.mode", havingValue = "mock", matchIfMissing = true)
public class MockAIContentProvider implements AIContentProvider {

  @Override
  public String getInterpretation(String stockCode, Integer year) {
    return switch (stockCode) {
      case "600519" ->
          String.format(
              "贵州茅台 %d 年财报显示，公司收入和利润继续保持高质量增长，品牌溢价和渠道掌控力依旧突出。高毛利、充沛现金流和稳健负债结构说明其经营韧性较强，适合从长期竞争力视角持续跟踪。",
              year);
      case "000858" ->
          String.format(
              "五粮液 %d 年财报表现稳健，收入和利润延续增长，高端产品结构升级仍在贡献利润弹性。公司在渠道治理和数字化经营上的投入继续改善效率，整体财务状态保持健康。",
              year);
      default -> String.format("该公司 %d 年财报整体表现平稳，建议结合行业景气度、公司竞争优势和现金流质量综合评估投资价值。", year);
    };
  }

  @Override
  public String getCompareAnalysis(String codeA, String codeB) {
    return "从财务对比结果来看，两家公司在盈利能力、偿债能力和成长节奏上各有侧重。建议结合行业周期、管理层执行力和估值水平综合判断，而不是只看单一指标。";
  }
}
