package com.financial.assistant.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.financial.assistant.dto.FinancialNewsView;
import com.financial.assistant.dto.PageResult;
import com.financial.assistant.entity.FinancialNews;
import com.financial.assistant.mapper.FinancialNewsMapper;
import com.financial.assistant.provider.akshare.AkshareCliClient;
import com.financial.assistant.service.impl.NewsServiceImpl;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NewsServiceImplTest {

  @Mock private FinancialNewsMapper financialNewsMapper;

  @Mock private AkshareCliClient akshareCliClient;

  @InjectMocks private NewsServiceImpl newsService;

  @Test
  void getFinancialNewsShouldReturnPagedViews() {
    Page<FinancialNews> page = new Page<>(1, 2);
    page.setRecords(
        List.of(
            buildNews(
                1L,
                "政策快讯",
                "市场继续关注流动性和风险偏好的边际变化。",
                "东方财富",
                LocalDateTime.of(2026, 4, 17, 11, 5)),
            buildNews(
                2L,
                "行业跟踪",
                "先进制造链景气度回升，机构关注订单和库存变化。",
                "东方财富",
                LocalDateTime.of(2026, 4, 17, 10, 48))));
    page.setTotal(2);

    when(financialNewsMapper.selectPage(any(Page.class), any())).thenReturn(page);

    PageResult<FinancialNewsView> result = newsService.getFinancialNews("快讯", 1, 2);

    assertEquals(2, result.getRecords().size());
    assertEquals(2L, result.getTotal());
    assertEquals("政策快讯", result.getRecords().get(0).getTitle());
    assertEquals("东方财富", result.getRecords().get(0).getSource());
    assertNotNull(result.getRecords().get(0).getSummary());
  }

  @Test
  void syncFinancialNewsShouldInsertUpdateAndPurgeExpiredRows() {
    FinancialNews existing =
        buildNews(
            8L,
            "重复快讯",
            "旧摘要",
            "东方财富",
            LocalDateTime.of(2026, 4, 17, 10, 30));
    existing.setUrl("https://old.example.com");

    when(akshareCliClient.fetchFinancialNews())
        .thenReturn(
            List.of(
                new AkshareCliClient.FinancialNewsPayload(
                    "新增快讯",
                    "新增摘要",
                    "东方财富",
                    "2026-04-17 11:05:00",
                    "https://example.com/1"),
                new AkshareCliClient.FinancialNewsPayload(
                    "重复快讯",
                    "更新摘要",
                    "东方财富",
                    "2026-04-17 10:30:00",
                    "https://example.com/2")));
    when(financialNewsMapper.selectOne(any())).thenReturn(null, existing);
    when(financialNewsMapper.delete(any())).thenReturn(2);

    int syncedCount = newsService.syncFinancialNews();

    assertEquals(2, syncedCount);

    ArgumentCaptor<FinancialNews> insertCaptor = ArgumentCaptor.forClass(FinancialNews.class);
    verify(financialNewsMapper).insert(insertCaptor.capture());
    FinancialNews inserted = insertCaptor.getValue();
    assertEquals("新增快讯", inserted.getTitle());
    assertEquals("新增摘要", inserted.getContent());
    assertEquals("东方财富", inserted.getSource());
    assertEquals(LocalDateTime.of(2026, 4, 17, 11, 5), inserted.getPublishTime());

    ArgumentCaptor<FinancialNews> updateCaptor = ArgumentCaptor.forClass(FinancialNews.class);
    verify(financialNewsMapper).updateById(updateCaptor.capture());
    FinancialNews updated = updateCaptor.getValue();
    assertEquals(8L, updated.getId());
    assertEquals("重复快讯", updated.getTitle());
    assertEquals("更新摘要", updated.getContent());
    assertEquals("https://example.com/2", updated.getUrl());

    verify(financialNewsMapper).delete(any());
  }

  private FinancialNews buildNews(
      Long id, String title, String content, String source, LocalDateTime publishTime) {
    FinancialNews news = new FinancialNews();
    news.setId(id);
    news.setTitle(title);
    news.setContent(content);
    news.setSource(source);
    news.setPublishTime(publishTime);
    news.setSyncTime(LocalDateTime.of(2026, 4, 17, 12, 0));
    return news;
  }
}
