package com.financial.assistant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.financial.assistant.dto.FinancialNewsView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.entity.FinancialNews;
import com.financial.assistant.mapper.FinancialNewsMapper;
import com.financial.assistant.provider.akshare.AkshareCliClient;
import com.financial.assistant.service.NewsService;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NewsServiceImpl implements NewsService {

  private static final int MAX_SIZE = 100;
  private static final int RETENTION_DAYS = 7;
  private static final int SUMMARY_MAX_LENGTH = 120;
  private static final DateTimeFormatter STANDARD_DATETIME =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final FinancialNewsMapper financialNewsMapper;
  private final AkshareCliClient akshareCliClient;

  @Override
  public PageResult<FinancialNewsView> getFinancialNews(String keyword, int page, int size) {
    int normalizedPage = Math.max(page, 1);
    int normalizedSize = Math.min(Math.max(size, 1), MAX_SIZE);

    LambdaQueryWrapper<FinancialNews> wrapper = new LambdaQueryWrapper<>();
    String normalizedKeyword = keyword == null ? "" : keyword.trim();
    if (!normalizedKeyword.isBlank()) {
      wrapper.and(
          nested ->
              nested
                  .like(FinancialNews::getTitle, normalizedKeyword)
                  .or()
                  .like(FinancialNews::getContent, normalizedKeyword)
                  .or()
                  .like(FinancialNews::getSource, normalizedKeyword));
    }
    wrapper
        .orderByDesc(FinancialNews::getPublishTime)
        .orderByDesc(FinancialNews::getSyncTime)
        .orderByDesc(FinancialNews::getId);

    Page<FinancialNews> result =
        financialNewsMapper.selectPage(new Page<>(normalizedPage, normalizedSize), wrapper);

    return new PageResult<>(
        result.getRecords().stream().map(this::toView).toList(),
        result.getTotal(),
        normalizedPage,
        normalizedSize);
  }

  @Override
  @Transactional
  public int syncFinancialNews() {
    LocalDateTime syncTime = LocalDateTime.now();
    int syncedCount = 0;

    for (AkshareCliClient.FinancialNewsPayload payload : akshareCliClient.fetchFinancialNews()) {
      if (payload == null || isBlank(payload.title())) {
        continue;
      }
      upsertFinancialNews(payload, syncTime);
      syncedCount++;
    }

    int purgedCount = purgeExpiredNews(syncTime.minusDays(RETENTION_DAYS));
    log.info("Synced {} financial news rows and purged {} expired rows", syncedCount, purgedCount);
    return syncedCount;
  }

  @Override
  @Transactional
  public int purgeExpiredNews(LocalDateTime expireBefore) {
    LocalDateTime cutoff =
        expireBefore == null ? LocalDateTime.now().minusDays(RETENTION_DAYS) : expireBefore;

    LambdaQueryWrapper<FinancialNews> wrapper = new LambdaQueryWrapper<>();
    wrapper.lt(FinancialNews::getPublishTime, cutoff)
        .or(
            nested ->
                nested
                    .isNull(FinancialNews::getPublishTime)
                    .lt(FinancialNews::getSyncTime, cutoff));
    return financialNewsMapper.delete(wrapper);
  }

  private void upsertFinancialNews(
      AkshareCliClient.FinancialNewsPayload payload, LocalDateTime syncTime) {
    LocalDateTime publishTime = parsePublishTime(payload.publishTime());
    LambdaQueryWrapper<FinancialNews> wrapper =
        new LambdaQueryWrapper<FinancialNews>()
            .eq(FinancialNews::getTitle, payload.title())
            .orderByDesc(FinancialNews::getId)
            .last("LIMIT 1");
    if (publishTime != null) {
      wrapper.eq(FinancialNews::getPublishTime, publishTime);
    } else if (!isBlank(payload.source())) {
      wrapper.eq(FinancialNews::getSource, payload.source().trim());
    }

    FinancialNews news = financialNewsMapper.selectOne(wrapper);
    if (news == null) {
      news = new FinancialNews();
    }

    news.setTitle(payload.title().trim());
    if (news.getId() == null || !isBlank(payload.content())) {
      news.setContent(blankToNull(payload.content()));
    }
    if (news.getId() == null || !isBlank(payload.source())) {
      news.setSource(blankToNull(payload.source()));
    }
    if (news.getId() == null || publishTime != null) {
      news.setPublishTime(publishTime);
    }
    if (news.getId() == null || !isBlank(payload.url())) {
      news.setUrl(blankToNull(payload.url()));
    }
    news.setSyncTime(syncTime);

    if (news.getId() == null) {
      financialNewsMapper.insert(news);
    } else {
      financialNewsMapper.updateById(news);
    }
  }

  private FinancialNewsView toView(FinancialNews news) {
    return new FinancialNewsView(
        news.getId(),
        news.getTitle(),
        buildSummary(news.getContent(), news.getTitle()),
        news.getSource(),
        news.getPublishTime(),
        news.getUrl());
  }

  private LocalDateTime parsePublishTime(String value) {
    if (isBlank(value)) {
      return null;
    }
    String normalized = value.trim();
    try {
      return LocalDateTime.parse(normalized);
    } catch (DateTimeParseException ignored) {
      log.debug("Financial news publishTime is not ISO datetime: {}", normalized);
    }

    try {
      return LocalDateTime.parse(normalized, STANDARD_DATETIME);
    } catch (DateTimeParseException exception) {
      try {
        return java.time.LocalDate.parse(normalized).atStartOfDay();
      } catch (DateTimeParseException ignored) {
        log.warn("Unable to parse financial news publishTime={}", normalized);
        return null;
      }
    }
  }

  private String buildSummary(String content, String fallbackTitle) {
    String normalized = normalizeText(content);
    if (normalized.isBlank()) {
      return normalizeText(fallbackTitle);
    }
    if (normalized.length() <= SUMMARY_MAX_LENGTH) {
      return normalized;
    }
    return normalized.substring(0, SUMMARY_MAX_LENGTH) + "...";
  }

  private String normalizeText(String value) {
    if (value == null) {
      return "";
    }
    return value.replaceAll("\\s+", " ").trim();
  }

  private boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private String blankToNull(String value) {
    return isBlank(value) ? null : value.trim();
  }
}
