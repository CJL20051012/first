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
              "贵州茅台 %d 年报显示，公司收入和利润继续保持高质量增长，品牌溢价和渠道掌控力依旧突出，高毛利与现金流表现说明经营韧性较强。",
              year);
      case "000858" ->
          String.format(
              "五粮液 %d 年报表现稳健，收入和利润延续增长，高端产品结构升级持续贡献利润弹性，整体财务状态保持健康。",
              year);
      default ->
          String.format(
              "该公司 %d 年报整体表现平稳，建议结合行业景气度、竞争优势和现金流质量进行综合判断。",
              year);
    };
  }

  @Override
  public String getCompareAnalysis(String codeA, String codeB, Integer year) {
    String yearLabel = year == null ? "最新年度" : year + " 年";
    return yearLabel
        + "的对比结果显示，两家公司在盈利、成长和现金流方面各有侧重。更强的一方适合稳健跟踪，另一方则需要结合估值和行业位置判断弹性。";
  }
}
