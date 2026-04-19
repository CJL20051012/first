package com.financial.assistant.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.financial.assistant.dto.MarketIndexView;
import com.financial.assistant.dto.SectorHotView;
import com.financial.assistant.entity.MarketIndex;
import com.financial.assistant.entity.SectorHot;
import com.financial.assistant.mapper.MarketIndexMapper;
import com.financial.assistant.mapper.SectorHotMapper;
import com.financial.assistant.provider.akshare.AkshareCliClient;
import com.financial.assistant.service.impl.MarketServiceImpl;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MarketServiceImplTest {

  @Mock private MarketIndexMapper marketIndexMapper;

  @Mock private SectorHotMapper sectorHotMapper;

  @Mock private AkshareCliClient akshareCliClient;

  @InjectMocks private MarketServiceImpl marketService;

  @Test
  void getMarketIndicesShouldReturnOrderedViews() {
    MarketIndex hsi = buildIndex("HSI", "恒生指数", null, null);
    MarketIndex shanghai = buildIndex("000001", "上证指数", 3150D, 0.5D);

    when(marketIndexMapper.selectList(any())).thenReturn(List.of(hsi, shanghai));

    List<MarketIndexView> views = marketService.getMarketIndices();

    assertEquals(2, views.size());
    assertEquals("000001", views.get(0).getCode());
    assertEquals("上证指数", views.get(0).getName());
    assertEquals(3150D, views.get(0).getPoint());
    assertEquals(0.5D, views.get(0).getChangePercent());
    assertEquals("HSI", views.get(1).getCode());
  }

  @Test
  void syncMarketIndicesShouldInsertAndPreserveExistingValuesWhenPayloadIsEmpty() {
    MarketIndex existing = buildIndex("000688", "科创50", 754.2D, -0.12D);
    existing.setId(8L);

    when(akshareCliClient.fetchMarketIndices())
        .thenReturn(
            List.of(
                new AkshareCliClient.MarketIndexPayload(
                    "000001", "上证指数", 3150D, 12.5D, 0.5D, 120000D, 230000000D, "2026-04-17 10:30:00"),
                new AkshareCliClient.MarketIndexPayload(
                    "000688", "科创50", null, null, null, null, null, null)));
    when(marketIndexMapper.selectOne(any())).thenReturn(null, existing);

    int syncedCount = marketService.syncMarketIndices();

    assertEquals(2, syncedCount);

    ArgumentCaptor<MarketIndex> insertCaptor = ArgumentCaptor.forClass(MarketIndex.class);
    verify(marketIndexMapper).insert(insertCaptor.capture());
    MarketIndex inserted = insertCaptor.getValue();
    assertEquals("000001", inserted.getCode());
    assertEquals(3150D, inserted.getPoint());
    assertEquals(LocalDateTime.of(2026, 4, 17, 10, 30), inserted.getUpdateTime());
    assertNotNull(inserted.getSyncTime());

    ArgumentCaptor<MarketIndex> updateCaptor = ArgumentCaptor.forClass(MarketIndex.class);
    verify(marketIndexMapper).updateById(updateCaptor.capture());
    MarketIndex updated = updateCaptor.getValue();
    assertEquals("000688", updated.getCode());
    assertEquals(754.2D, updated.getPoint());
    assertEquals(-0.12D, updated.getChangePercent());
    assertNotNull(updated.getSyncTime());
  }

  @Test
  void getHotSectorsShouldUseLatestTradeDateAndReturnSortedViews() {
    LocalDate latestTradeDate = LocalDate.of(2026, 4, 17);
    SectorHot marker = new SectorHot();
    marker.setTradeDate(latestTradeDate);

    when(sectorHotMapper.selectList(any()))
        .thenReturn(
            List.of(marker),
            List.of(
                buildSector("消费电子", 1.18D, 210.3D, "立讯精密", 63, latestTradeDate),
                buildSector("算力租赁", 3.66D, 88.2D, "中贝通信", 48, latestTradeDate),
                buildSector("低空经济", 2.51D, 132.5D, "万丰奥威", 41, latestTradeDate)));

    List<SectorHotView> views = marketService.getHotSectors(null, 2);

    assertEquals(2, views.size());
    assertEquals("算力租赁", views.get(0).getSectorName());
    assertEquals("低空经济", views.get(1).getSectorName());
    assertEquals(latestTradeDate, views.get(0).getTradeDate());
  }

  @Test
  void syncHotSectorsShouldInsertAndPreserveExistingValuesWhenPayloadIsPartial() {
    LocalDate tradeDate = LocalDate.of(2026, 4, 17);
    SectorHot existing = buildSector("CPO 光模块", 3.42D, 145.2D, "中际旭创", 37, tradeDate);
    existing.setId(12L);

    when(akshareCliClient.fetchHotSectors())
        .thenReturn(
            List.of(
                new AkshareCliClient.SectorHotPayload(
                    "算力租赁", 2.66D, 88.2D, "中贝通信", 48, "2026-04-17"),
                new AkshareCliClient.SectorHotPayload(
                    "CPO 光模块", null, null, null, null, "2026-04-17")));
    when(sectorHotMapper.selectOne(any())).thenReturn(null, existing);

    int syncedCount = marketService.syncHotSectors();

    assertEquals(2, syncedCount);

    ArgumentCaptor<SectorHot> insertCaptor = ArgumentCaptor.forClass(SectorHot.class);
    verify(sectorHotMapper).insert(insertCaptor.capture());
    SectorHot inserted = insertCaptor.getValue();
    assertEquals("算力租赁", inserted.getSectorName());
    assertEquals(2.66D, inserted.getChangePercent());
    assertEquals(88.2D, inserted.getTurnoverAmount());
    assertEquals("中贝通信", inserted.getLeadingStock());
    assertEquals(48, inserted.getStockCount());
    assertEquals(tradeDate, inserted.getTradeDate());
    assertNotNull(inserted.getSyncTime());

    ArgumentCaptor<SectorHot> updateCaptor = ArgumentCaptor.forClass(SectorHot.class);
    verify(sectorHotMapper).updateById(updateCaptor.capture());
    SectorHot updated = updateCaptor.getValue();
    assertEquals("CPO 光模块", updated.getSectorName());
    assertEquals(3.42D, updated.getChangePercent());
    assertEquals(145.2D, updated.getTurnoverAmount());
    assertEquals("中际旭创", updated.getLeadingStock());
    assertEquals(37, updated.getStockCount());
    assertEquals(tradeDate, updated.getTradeDate());
    assertNotNull(updated.getSyncTime());
  }

  private MarketIndex buildIndex(String code, String name, Double point, Double changePercent) {
    MarketIndex index = new MarketIndex();
    index.setCode(code);
    index.setName(name);
    index.setPoint(point);
    index.setChangePercent(changePercent);
    return index;
  }

  private SectorHot buildSector(
      String sectorName,
      Double changePercent,
      Double turnoverAmount,
      String leadingStock,
      Integer stockCount,
      LocalDate tradeDate) {
    SectorHot sectorHot = new SectorHot();
    sectorHot.setSectorName(sectorName);
    sectorHot.setChangePercent(changePercent);
    sectorHot.setTurnoverAmount(turnoverAmount);
    sectorHot.setLeadingStock(leadingStock);
    sectorHot.setStockCount(stockCount);
    sectorHot.setTradeDate(tradeDate);
    return sectorHot;
  }
}
