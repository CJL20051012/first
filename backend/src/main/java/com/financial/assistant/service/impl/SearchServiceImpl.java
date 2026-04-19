package com.financial.assistant.service.impl;

import com.financial.assistant.dto.FinancialNewsView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.ReportSnapshotView;
import com.financial.assistant.dto.SearchViewpointQuery;
import com.financial.assistant.dto.StockSearchQuery;
import com.financial.assistant.dto.ViewpointView;
import com.financial.assistant.entity.StockBasic;
import com.financial.assistant.service.NewsService;
import com.financial.assistant.service.ResearchService;
import com.financial.assistant.service.SearchService;
import com.financial.assistant.service.StockService;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

  private final StockService stockService;
  private final NewsService newsService;
  private final ResearchService researchService;

  @Override
  public PageResult<ViewpointView> searchViewpoints(SearchViewpointQuery query, Long userId) {
    SearchViewpointQuery safeQuery = query == null ? new SearchViewpointQuery() : query;
    int page = safePage(safeQuery.getPage());
    int size = safeSize(safeQuery.getSize());
    String keyword = normalizeText(safeQuery.getKeyword());
    String industry = normalizeText(safeQuery.getIndustry());
    String market = normalizeText(safeQuery.getMarket());
    Integer recentDays = normalizeRecentDays(safeQuery.getRecentDays());

    if (keyword.isBlank() && industry.isBlank() && market.isBlank()) {
      return new PageResult<>(List.of(), 0, page, size);
    }

    List<ViewpointView> merged = new ArrayList<>();
    merged.addAll(buildStockViewpoints(keyword, industry, market, Math.min(size, 4)));
    merged.addAll(buildNewsViewpoints(keyword, recentDays, Math.min(size, 4)));
    if (userId != null) {
      merged.addAll(buildReportViewpoints(userId, keyword, recentDays, Math.min(size, 4)));
    }

    Map<String, ViewpointView> deduplicated = new LinkedHashMap<>();
    merged.forEach(item -> deduplicated.putIfAbsent(item.getId(), item));

    List<ViewpointView> sorted =
        deduplicated.values().stream()
            .sorted(
                Comparator.comparing(
                        ViewpointView::getPublishedAt,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(ViewpointView::getTitle, Comparator.nullsLast(String::compareTo)))
            .toList();

    int fromIndex = Math.min((page - 1) * size, sorted.size());
    int toIndex = Math.min(fromIndex + size, sorted.size());
    return new PageResult<>(sorted.subList(fromIndex, toIndex), sorted.size(), page, size);
  }

  private List<ViewpointView> buildStockViewpoints(
      String keyword, String industry, String market, int size) {
    StockSearchQuery stockQuery = new StockSearchQuery();
    stockQuery.setKeyword(keyword);
    stockQuery.setIndustry(industry.isBlank() ? null : industry);
    stockQuery.setMarket(market.isBlank() ? null : market);
    stockQuery.setPage(1);
    stockQuery.setSize(Math.max(size, 3));

    List<StockBasic> stocks = stockService.searchStocks(stockQuery, null).getRecords();
    List<ViewpointView> viewpoints = new ArrayList<>();
    LocalDateTime baseTime = LocalDateTime.now();

    for (int index = 0; index < stocks.size() && index < size; index++) {
      StockBasic stock = stocks.get(index);
      String stockCode = blankFallback(stock.getCode(), "");
      String stockName = blankFallback(stock.getName(), stockCode);
      String title = stockName + " Financial View";
      String summary =
          String.format(
              Locale.ROOT,
              "%s score %.1f, ROE %s, revenue growth %s. Continue on the stock detail page for full fundamentals.",
              stockName,
              safeNumber(stock.getScore()),
              formatPercent(stock.getRoe()),
              formatPercent(stock.getYoyRevenue()));
      viewpoints.add(
          new ViewpointView(
              "stock-" + stockCode,
              title,
              summary,
              "Fundamental",
              "Stock Search",
              stockCode,
              "/stock/" + stockCode,
              baseTime.minusMinutes(index * 11L)));
    }

    return viewpoints;
  }

  private List<ViewpointView> buildNewsViewpoints(String keyword, Integer recentDays, int size) {
    if (keyword.isBlank()) {
      return List.of();
    }

    List<FinancialNewsView> records =
        newsService.getFinancialNews(keyword, 1, Math.max(size, 4)).getRecords();
    LocalDateTime expireBefore =
        recentDays == null ? null : LocalDateTime.now().minusDays(Math.max(recentDays, 1));

    return records.stream()
        .filter(
            item ->
                expireBefore == null
                    || item.getPublishTime() == null
                    || !item.getPublishTime().isBefore(expireBefore))
        .limit(size)
        .map(
            item ->
                new ViewpointView(
                    "news-" + item.getId(),
                    item.getTitle(),
                    blankFallback(item.getSummary(), item.getTitle()),
                    "News",
                    blankFallback(item.getSource(), "Financial News"),
                    null,
                    buildNewsRoute(keyword),
                    item.getPublishTime()))
        .toList();
  }

  private List<ViewpointView> buildReportViewpoints(
      Long userId, String keyword, Integer recentDays, int size) {
    PageResult<ReportSnapshotView> pageResult =
        researchService.getSavedReports(
            userId, 1, Math.max(size, 4), keyword, null, "created_desc", recentDays);

    return pageResult.getRecords().stream()
        .limit(size)
        .map(
            item ->
                new ViewpointView(
                    "report-" + item.getId(),
                    blankFallback(item.getStockName(), blankFallback(item.getStockCode(), "Saved Report"))
                        + " "
                        + blankFallback(
                            item.getYear() == null ? null : item.getYear() + " Report",
                            "Saved Report"),
                    blankFallback(
                        item.getSummary(),
                        "Saved research snapshot. Open the reports center for the full content."),
                    "My Report",
                    "Saved Snapshot",
                    item.getStockCode(),
                    "/reports",
                    item.getCreateTime()))
        .toList();
  }

  private int safePage(Integer page) {
    return page == null ? 1 : Math.max(page, 1);
  }

  private int safeSize(Integer size) {
    return size == null ? 10 : Math.min(Math.max(size, 1), 50);
  }

  private Integer normalizeRecentDays(Integer recentDays) {
    if (recentDays == null) {
      return 30;
    }
    return Math.min(Math.max(recentDays, 1), 365);
  }

  private String buildNewsRoute(String keyword) {
    return "/search?q=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8);
  }

  private String normalizeText(String value) {
    return value == null ? "" : value.trim();
  }

  private String blankFallback(String value, String fallback) {
    return value == null || value.isBlank() ? fallback : value;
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
