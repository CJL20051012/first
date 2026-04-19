package com.financial.assistant.service.impl;

import com.financial.assistant.dto.AISignalView;
import com.financial.assistant.dto.ContentResponse;
import com.financial.assistant.dto.SectorHotView;
import com.financial.assistant.dto.StockScreenerQuery;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.provider.AIContentProvider;
import com.financial.assistant.provider.AIContentResult;
import com.financial.assistant.provider.mock.MockAIContentProvider;
import com.financial.assistant.provider.real.DeepSeekAIContentProvider;
import com.financial.assistant.service.AIService;
import com.financial.assistant.service.MarketService;
import com.financial.assistant.service.StockService;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AIServiceImpl implements AIService {

  private static final DateTimeFormatter SIGNAL_TIME_FORMATTER =
      DateTimeFormatter.ofPattern("HH:mm");

  private final AIContentProvider aiContentProvider;
  private final StockService stockService;
  private final MarketService marketService;

  @Override
  public ContentResponse getInterpretation(String stockCode, Integer year) {
    if (aiContentProvider instanceof DeepSeekAIContentProvider deepSeekProvider) {
      AIContentResult result = deepSeekProvider.getInterpretationResult(stockCode, year);
      return new ContentResponse(
          result.getContent(),
          result.getProvider(),
          result.getSource(),
          result.isFallback(),
          result.getGeneratedAt());
    }

    String content = aiContentProvider.getInterpretation(stockCode, year);
    boolean mockSource = aiContentProvider instanceof MockAIContentProvider;
    return new ContentResponse(
        content,
        mockSource ? "mock" : "template",
        mockSource ? "mock" : "template",
        false,
        LocalDateTime.now());
  }

  @Override
  public List<AISignalView> getSignals(Integer limit) {
    int normalizedLimit = limit == null ? 4 : Math.min(Math.max(limit, 1), 10);
    List<AISignalView> signals = new ArrayList<>();
    LocalDateTime now = LocalDateTime.now();

    List<SectorHotView> hotSectors = marketService.getHotSectors(null, Math.min(normalizedLimit, 2));
    for (int index = 0; index < hotSectors.size() && signals.size() < normalizedLimit; index++) {
      SectorHotView sector = hotSectors.get(index);
      LocalDateTime signalTime = now.minusMinutes(index * 13L);
      String sectorName = sector.getSectorName();
      String leadingStock =
          sector.getLeadingStock() == null ? "leader pending" : sector.getLeadingStock();
      signals.add(
          new AISignalView(
              signalTime.format(SIGNAL_TIME_FORMATTER),
              "Sector Signal",
              String.format(
                  Locale.ROOT,
                  "%s sector is moving %s, focus on leader %s. Open search for related names.",
                  sectorName,
                  formatPercent(sector.getChangePercent()),
                  leadingStock),
              "/search?q=" + URLEncoder.encode(sectorName, StandardCharsets.UTF_8)));
    }

    StockScreenerQuery screenerQuery = new StockScreenerQuery();
    screenerQuery.setSortBy("factorScore");
    screenerQuery.setOrder("desc");
    screenerQuery.setPage(1);
    screenerQuery.setSize(normalizedLimit);

    List<StockBasic> stocks = stockService.screenStocks(screenerQuery).getRecords();
    for (int index = 0; index < stocks.size() && signals.size() < normalizedLimit; index++) {
      StockBasic stock = stocks.get(index);
      LocalDateTime signalTime = now.minusMinutes(5L + index * 9L);
      signals.add(
          new AISignalView(
              signalTime.format(SIGNAL_TIME_FORMATTER),
              "AI Earnings Read",
              String.format(
                  Locale.ROOT,
                  "%s(%s) scores %.1f, ROE %s, revenue growth %s. Open detail for the annual summary.",
                  stock.getName(),
                  stock.getCode(),
                  safeNumber(stock.getScore()),
                  formatPercent(stock.getRoe()),
                  formatPercent(stock.getYoyRevenue())),
              "/stock/" + stock.getCode()));
    }

    return signals.stream().limit(normalizedLimit).toList();
  }

  private double safeNumber(Double value) {
    return value == null ? 0D : value;
  }

  private String formatPercent(Double value) {
    if (value == null) {
      return "--";
    }
    double percent = Math.abs(value) <= 1D ? value * 100D : value;
    return String.format(Locale.ROOT, "%s%.1f%%", percent >= 0 ? "+" : "", percent);
  }
}
