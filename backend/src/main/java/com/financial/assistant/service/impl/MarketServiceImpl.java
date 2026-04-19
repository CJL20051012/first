package com.financial.assistant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.dto.MarketIndexView;
import com.financial.assistant.dto.SectorHotView;
import com.financial.assistant.entity.MarketIndex;
import com.financial.assistant.entity.SectorHot;
import com.financial.assistant.mapper.MarketIndexMapper;
import com.financial.assistant.mapper.SectorHotMapper;
import com.financial.assistant.provider.akshare.AkshareCliClient;
import com.financial.assistant.service.MarketService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class MarketServiceImpl implements MarketService {

  private static final DateTimeFormatter DATETIME_FORMATTER =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final Map<String, Integer> INDEX_ORDER =
      Map.of("000001", 1, "399001", 2, "399006", 3, "000688", 4, "HSI", 5);

  private final MarketIndexMapper marketIndexMapper;
  private final SectorHotMapper sectorHotMapper;
  private final AkshareCliClient akshareCliClient;

  @Override
  public List<MarketIndexView> getMarketIndices() {
    return marketIndexMapper.selectList(new LambdaQueryWrapper<MarketIndex>())
        .stream()
        .sorted(Comparator.comparingInt(index -> INDEX_ORDER.getOrDefault(index.getCode(), 999)))
        .map(this::toView)
        .toList();
  }

  @Override
  @Transactional
  public int syncMarketIndices() {
    LocalDateTime syncTime = LocalDateTime.now();
    List<AkshareCliClient.MarketIndexPayload> payloads = akshareCliClient.fetchMarketIndices();
    int syncedCount = 0;

    for (AkshareCliClient.MarketIndexPayload payload : payloads) {
      if (payload == null || isBlank(payload.code())) {
        continue;
      }
      upsertMarketIndex(payload, syncTime);
      syncedCount++;
    }

    if (syncedCount == 0) {
      log.warn("No market indices were synced. Existing index records will be kept.");
    }
    log.info("Synced {} market index rows", syncedCount);
    return syncedCount;
  }

  @Override
  public List<SectorHotView> getHotSectors(String date, Integer limit) {
    LocalDate tradeDate = resolveTradeDate(date);
    if (tradeDate == null) {
      return List.of();
    }

    return sectorHotMapper.selectList(
            new LambdaQueryWrapper<SectorHot>().eq(SectorHot::getTradeDate, tradeDate))
        .stream()
        .sorted(
            Comparator.comparing(
                    SectorHot::getChangePercent, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(
                    SectorHot::getTurnoverAmount, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(
                    SectorHot::getSectorName, Comparator.nullsLast(Comparator.naturalOrder())))
        .limit(normalizeLimit(limit))
        .map(this::toSectorHotView)
        .toList();
  }

  @Override
  @Transactional
  public int syncHotSectors() {
    LocalDateTime syncTime = LocalDateTime.now();
    List<AkshareCliClient.SectorHotPayload> payloads = akshareCliClient.fetchHotSectors();
    int syncedCount = 0;

    for (AkshareCliClient.SectorHotPayload payload : payloads) {
      if (payload == null || isBlank(payload.sectorName())) {
        continue;
      }
      upsertSectorHot(payload, syncTime);
      syncedCount++;
    }

    if (syncedCount == 0) {
      log.warn("No hot sector records were synced. Existing hot sector rows will be kept.");
    }
    log.info("Synced {} hot sector rows", syncedCount);
    return syncedCount;
  }

  private void upsertMarketIndex(
      AkshareCliClient.MarketIndexPayload payload, LocalDateTime syncTime) {
    MarketIndex index =
        marketIndexMapper.selectOne(
            new LambdaQueryWrapper<MarketIndex>()
                .eq(MarketIndex::getCode, payload.code())
                .last("LIMIT 1"));
    if (index == null) {
      index = new MarketIndex();
    }

    index.setCode(payload.code());
    index.setName(payload.name());
    if (index.getId() == null || hasMarketData(payload)) {
      index.setPoint(payload.point());
      index.setChangeAmount(payload.changeAmount());
      index.setChangePercent(payload.changePercent());
      index.setVolume(payload.volume());
      index.setAmount(payload.amount());
      index.setUpdateTime(parseUpdateTime(payload.updateTime()));
    } else if (!"HSI".equals(payload.code())) {
      log.warn("Market index {} returned without quote fields; keeping existing values", payload.code());
    }
    index.setSyncTime(syncTime);

    if (index.getId() == null) {
      marketIndexMapper.insert(index);
    } else {
      marketIndexMapper.updateById(index);
    }
  }

  private void upsertSectorHot(AkshareCliClient.SectorHotPayload payload, LocalDateTime syncTime) {
    LocalDate tradeDate = parseSectorTradeDate(payload.tradeDate(), syncTime.toLocalDate());
    SectorHot sectorHot =
        sectorHotMapper.selectOne(
            new LambdaQueryWrapper<SectorHot>()
                .eq(SectorHot::getSectorName, payload.sectorName())
                .eq(SectorHot::getTradeDate, tradeDate)
                .last("LIMIT 1"));
    if (sectorHot == null) {
      sectorHot = new SectorHot();
    }

    sectorHot.setSectorName(payload.sectorName());
    if (sectorHot.getId() == null || payload.changePercent() != null) {
      sectorHot.setChangePercent(payload.changePercent());
    }
    if (sectorHot.getId() == null || payload.turnoverAmount() != null) {
      sectorHot.setTurnoverAmount(payload.turnoverAmount());
    }
    if (sectorHot.getId() == null || !isBlank(payload.leadingStock())) {
      sectorHot.setLeadingStock(blankToNull(payload.leadingStock()));
    }
    if (sectorHot.getId() == null || payload.stockCount() != null) {
      sectorHot.setStockCount(payload.stockCount());
    }
    sectorHot.setTradeDate(tradeDate);
    sectorHot.setSyncTime(syncTime);

    if (sectorHot.getId() == null) {
      sectorHotMapper.insert(sectorHot);
    } else {
      sectorHotMapper.updateById(sectorHot);
    }
  }

  private MarketIndexView toView(MarketIndex index) {
    return new MarketIndexView(
        index.getCode(),
        index.getName(),
        index.getPoint(),
        index.getChangeAmount(),
        index.getChangePercent(),
        index.getUpdateTime());
  }

  private SectorHotView toSectorHotView(SectorHot sectorHot) {
    return new SectorHotView(
        sectorHot.getSectorName(),
        sectorHot.getChangePercent(),
        sectorHot.getTurnoverAmount(),
        sectorHot.getLeadingStock(),
        sectorHot.getStockCount(),
        sectorHot.getTradeDate());
  }

  private LocalDateTime parseUpdateTime(String value) {
    if (isBlank(value)) {
      return null;
    }

    String normalized = value.trim();
    try {
      return LocalDateTime.parse(normalized);
    } catch (DateTimeParseException ignored) {
      log.debug("Market index update_time is not ISO datetime: {}", normalized);
    }

    try {
      return LocalDateTime.parse(normalized, DATETIME_FORMATTER);
    } catch (DateTimeParseException ignored) {
      log.debug("Market index update_time is not standard datetime: {}", normalized);
    }

    try {
      return LocalDate.parse(normalized).atStartOfDay();
    } catch (DateTimeParseException exception) {
      log.warn("Unable to parse market index update_time={}", normalized);
      return null;
    }
  }

  private LocalDate resolveTradeDate(String date) {
    if (isBlank(date)) {
      return findLatestSectorTradeDate();
    }
    return parseSectorTradeDate(date, null);
  }

  private LocalDate findLatestSectorTradeDate() {
    return sectorHotMapper
        .selectList(
            new QueryWrapper<SectorHot>()
                .select("trade_date")
                .orderByDesc("trade_date")
                .last("LIMIT 1"))
        .stream()
        .map(SectorHot::getTradeDate)
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null);
  }

  private LocalDate parseSectorTradeDate(String value, LocalDate fallback) {
    if (isBlank(value)) {
      return fallback;
    }
    try {
      return LocalDate.parse(value.trim());
    } catch (DateTimeParseException exception) {
      throw new BusinessException(400, ErrorKeys.VALIDATION_ERROR, "date格式必须为yyyy-MM-dd");
    }
  }

  private int normalizeLimit(Integer limit) {
    if (limit == null) {
      return 5;
    }
    return Math.min(Math.max(limit, 1), 20);
  }

  private boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private boolean hasMarketData(AkshareCliClient.MarketIndexPayload payload) {
    return payload.point() != null
        || payload.changeAmount() != null
        || payload.changePercent() != null
        || payload.volume() != null
        || payload.amount() != null;
  }

  private String blankToNull(String value) {
    return isBlank(value) ? null : value.trim();
  }
}
