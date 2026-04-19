package com.financial.assistant.controller;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.dto.ResearchReport;
import com.financial.assistant.entity.FinancialNews;
import com.financial.assistant.entity.Notification;
import com.financial.assistant.entity.User;
import com.financial.assistant.mapper.FinancialNewsMapper;
import com.financial.assistant.mapper.NotificationMapper;
import com.financial.assistant.mapper.UserMapper;
import com.financial.assistant.provider.akshare.AkshareCliClient;
import com.financial.assistant.util.JwtUtil;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class V2ApiIntegrationTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @Autowired private JwtUtil jwtUtil;

  @Autowired private UserMapper userMapper;

  @Autowired private FinancialNewsMapper financialNewsMapper;

  @Autowired private NotificationMapper notificationMapper;

  @MockBean private AkshareCliClient akshareCliClient;

  @Test
  void screenerSupportsFiltersPaginationSortingAndValidation() throws Exception {
    mockMvc
        .perform(
            get("/api/stock/screener")
                .param("keyword", "600519")
                .param("industry", "白酒")
                .param("minRoe", "0.30")
                .param("maxDebtRatio", "0.23")
                .param("minYoyRevenue", "0.10")
                .param("minFactorScore", "60")
                .param("sortBy", "factorScore")
                .param("order", "desc")
                .param("page", "1")
                .param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.page").value(1))
        .andExpect(jsonPath("$.data.size").value(10))
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records[0].code").value("600519"))
        .andExpect(jsonPath("$.data.records[0].factorScore").exists())
        .andExpect(jsonPath("$.data.records[0].factorSummary", not(blankOrNullString())));

    mockMvc
        .perform(get("/api/stock/screener").param("minRoe", "0.90").param("page", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.total").value(0))
        .andExpect(jsonPath("$.data.records", hasSize(0)));

    mockMvc
        .perform(get("/api/stock/screener").param("page", "0"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value(400));

    mockMvc
        .perform(get("/api/stock/screener").param("size", "101"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value(400));
  }

  @Test
  void stockSearchSupportsFiltersPaginationAndValidation() throws Exception {
    mockMvc
        .perform(
            get("/api/stock/search")
                .param("keyword", "600")
                .param("industry", "白酒")
                .param("market", "A股")
                .param("page", "1")
                .param("size", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.page").value(1))
        .andExpect(jsonPath("$.data.size").value(1))
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records[0].code").value("600519"))
        .andExpect(jsonPath("$.data.records[0].factorScore").exists());

    mockMvc
        .perform(get("/api/stock/search").param("keyword", "600519").param("page", "0"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value(400));

    mockMvc
        .perform(get("/api/stock/search").param("keyword", "600519").param("size", "101"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value(400));
  }

  @Test
  void stockSearchReturnsRequestedFirstPageWithSizeFive() throws Exception {
    mockMvc
        .perform(get("/api/stock/search").param("keyword", "0").param("page", "1").param("size", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.page").value(1))
        .andExpect(jsonPath("$.data.size").value(5))
        .andExpect(jsonPath("$.data.total").value(5))
        .andExpect(jsonPath("$.data.records", hasSize(5)));
  }

  @Test
  @Disabled("Use escaped literals in the replacement test to avoid terminal encoding issues.")
  void stockSearchCombinesKeywordAndIndustryFilters() throws Exception {
    mockMvc
        .perform(
            get("/api/stock/search")
                .param("keyword", "600")
                .param("industry", "鐧介厭")
                .param("page", "1")
                .param("size", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.page").value(1))
        .andExpect(jsonPath("$.data.size").value(5))
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records", hasSize(1)))
        .andExpect(jsonPath("$.data.records[0].code").value("600519"));
  }

  @Test
  void stockSearchCombinesKeywordAndIndustryFiltersWithEscapedIndustryValue() throws Exception {
    mockMvc
        .perform(
            get("/api/stock/search")
                .param("keyword", "600")
                .param("industry", "\u767d\u9152")
                .param("page", "1")
                .param("size", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.page").value(1))
        .andExpect(jsonPath("$.data.size").value(5))
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records", hasSize(1)))
        .andExpect(jsonPath("$.data.records[0].code").value("600519"));
  }

  @Test
  void financialNewsEndpointIsPublicAndReturnsPagedResults() throws Exception {
    FinancialNews news = new FinancialNews();
    news.setTitle("财经快讯集成测试-7601");
    news.setContent("财经快讯集成测试摘要，验证分页结果与公开访问。");
    news.setSource("东方财富");
    news.setPublishTime(LocalDateTime.of(2026, 4, 17, 11, 5));
    news.setUrl("https://example.com/news/7601");
    news.setSyncTime(LocalDateTime.of(2026, 4, 17, 11, 6));
    financialNewsMapper.insert(news);

    mockMvc
        .perform(
            get("/api/news/financial")
                .param("keyword", "7601")
                .param("page", "1")
                .param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.page").value(1))
        .andExpect(jsonPath("$.data.size").value(10))
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records[0].title").value("财经快讯集成测试-7601"))
        .andExpect(jsonPath("$.data.records[0].summary", not(blankOrNullString())));

    mockMvc
        .perform(get("/api/news/financial").param("page", "0"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value(400));
  }

  @Test
  void notificationsEndpointsAreProtectedAndSupportReadState() throws Exception {
    Notification notification = new Notification();
    notification.setUserId(7601L);
    notification.setType("system");
    notification.setTitle("通知集成测试");
    notification.setContent("验证通知列表、已读和未读数。");
    notification.setIsRead(false);
    notification.setCreateTime(LocalDateTime.of(2026, 4, 17, 12, 0));
    notificationMapper.insert(notification);

    mockMvc
        .perform(get("/api/notifications"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(401));

    String token = bearerToken(7601L);
    mockMvc
        .perform(get("/api/notifications").header("Authorization", token).param("unreadOnly", "true"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.total").value(greaterThanOrEqualTo(1)))
        .andExpect(jsonPath("$.data.records[0].title").value("通知集成测试"))
        .andExpect(jsonPath("$.data.records[0].isRead").value(false));

    mockMvc
        .perform(get("/api/notifications/unread-count").header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").value(greaterThanOrEqualTo(1)));

    mockMvc
        .perform(post("/api/notifications/" + notification.getId() + "/read").header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200));

    mockMvc
        .perform(patch("/api/notifications/" + notification.getId() + "/read").header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200));

    mockMvc
        .perform(get("/api/notifications/unread-count").header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").value(0));
  }

  @Test
  void researchReportFlowProtectsWritesAndReturnsSnapshotDetailForOwner() throws Exception {
    mockMvc
        .perform(get("/api/research/report/600519").param("year", "2024"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.summary", not(blankOrNullString())))
        .andExpect(jsonPath("$.data.aiAnalysisBlocks", hasSize(greaterThanOrEqualTo(1))))
        .andExpect(jsonPath("$.data.factorScorecard.factorScore").exists())
        .andExpect(jsonPath("$.data.dataQualityWarnings").isArray());

    ResearchReport report =
        new ResearchReport(
            "摘要",
            "公司概况",
            "财务亮点",
            "成长性分析",
            "现金流分析",
            "风险提示",
            "AI 总结");
    String saveBody =
        objectMapper.writeValueAsString(
            Map.of("stockCode", "600519", "year", 2024, "report", report));

    mockMvc
        .perform(
            post("/api/research/report/save")
                .contentType(MediaType.APPLICATION_JSON)
                .content(saveBody))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(401));

    String ownerToken = bearerToken(7201L);
    mockMvc
        .perform(
            post("/api/research/report/save")
                .header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(saveBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200));

    mockMvc
        .perform(get("/api/notifications/unread-count").header("Authorization", ownerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data").value(greaterThanOrEqualTo(1)));

    mockMvc
        .perform(
            get("/api/notifications")
                .header("Authorization", ownerToken)
                .param("unreadOnly", "true")
                .param("page", "1")
                .param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.records[0].type").value("report_ready"))
        .andExpect(jsonPath("$.data.records[0].title").value("贵州茅台 研报已保存"));

    MvcResult reportsResult =
        mockMvc
            .perform(
                get("/api/research/reports")
                    .header("Authorization", ownerToken)
                    .param("keyword", "600519")
                    .param("page", "1")
                    .param("size", "20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.records[0].stockCode").value("600519"))
            .andExpect(jsonPath("$.data.total", greaterThanOrEqualTo(1)))
            .andReturn();

    Long reportId =
        objectMapper
            .readTree(reportsResult.getResponse().getContentAsString())
            .at("/data/records/0/id")
            .asLong();

    mockMvc
        .perform(get("/api/research/reports/" + reportId).header("Authorization", ownerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.id").value(reportId))
        .andExpect(jsonPath("$.data.report.summary").value("摘要"))
        .andExpect(jsonPath("$.data.report.aiConclusion").value("AI 总结"));

    mockMvc
        .perform(get("/api/research/reports/" + reportId).header("Authorization", bearerToken(7202L)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value(404));

    mockMvc
        .perform(get("/api/research/reports").param("page", "1").param("size", "20"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(401));
  }

  @Test
  void systemSyncStatusIsProtectedAndReturnsFrontendDto() throws Exception {
    ensureUser(7301L, "admin-test", "ADMIN");

    mockMvc
        .perform(get("/api/system/sync-status"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(401));

    mockMvc
        .perform(get("/api/system/sync-status").header("Authorization", bearerToken(7301L)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.dataSource").value("akshare"))
        .andExpect(jsonPath("$.data.stockCount").exists())
        .andExpect(jsonPath("$.data.syncStatus").exists())
        .andExpect(jsonPath("$.data.recentLogs").isArray())
        .andExpect(jsonPath("$.data.dataCoverage").exists())
        .andExpect(jsonPath("$.data.dataQualityWarnings").isArray())
        .andExpect(jsonPath("$.data.status").doesNotExist());

    mockMvc
        .perform(get("/api/admin/system/sync-status").header("Authorization", bearerToken(7301L)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200));

    mockMvc
        .perform(get("/api/admin/system/sync-status").header("Authorization", bearerToken(7302L)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value(403));
  }

  @Test
  void userFavoritesAndHistoryReturnPagedResultsWithLegacyDefaults() throws Exception {
    ensureUser(7401L, "favorites-user", "USER");
    String token = bearerToken(7401L);

    mockMvc
        .perform(
            post("/api/user/favorite")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stockCode\":\"600519\",\"stockName\":\"贵州茅台\"}"))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/api/user/favorites").header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.page").value(1))
        .andExpect(jsonPath("$.data.size").value(20))
        .andExpect(jsonPath("$.data.records[0].stockCode").value("600519"));

    mockMvc
        .perform(
            get("/api/user/favorites")
                .header("Authorization", token)
                .param("page", "1")
                .param("size", "200"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.size").value(100));

    mockMvc
        .perform(get("/api/stock/search").header("Authorization", token).param("keyword", "000858"))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/api/user/history").header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.page").value(1))
        .andExpect(jsonPath("$.data.size").value(20))
        .andExpect(jsonPath("$.data.records[0].stockCode").value("000858"));

    mockMvc
        .perform(get("/api/user/history").header("Authorization", token).param("page", "0"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value(400));
  }

  @Test
  void userPreferencesEndpointsRequireAuthAndPersistValues() throws Exception {
    ensureUser(7501L, "preferences-user", "USER");
    String token = bearerToken(7501L);

    mockMvc
        .perform(get("/api/user/preferences"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(401));

    mockMvc
        .perform(get("/api/user/preferences").header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.compactMode").value(false))
        .andExpect(jsonPath("$.data.chartPreference").value("line"));

    mockMvc
        .perform(
            put("/api/user/preferences")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"compactMode\":true,\"chartPreference\":\"bar\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200));

    mockMvc
        .perform(get("/api/user/preferences").header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.compactMode").value(true))
        .andExpect(jsonPath("$.data.chartPreference").value("bar"))
        .andExpect(jsonPath("$.data.updateTime").isNotEmpty());
  }

  @Test
  void userImportEndpointRequiresAuthAndReturnsSummary() throws Exception {
    ensureUser(7502L, "import-user", "USER");
    String token = bearerToken(7502L);
    MockMultipartFile file =
        new MockMultipartFile(
            "file",
            "favorites.csv",
            "text/csv",
            String.join(
                    "\n",
                    "stockCode,stockName",
                    "600519,Maotai",
                    "000001,Pingan",
                    "ABC123,Invalid",
                    "000001,Pingan Duplicate")
                .getBytes(StandardCharsets.UTF_8));

    mockMvc
        .perform(multipart("/api/user/import").file(file))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(401));

    mockMvc
        .perform(multipart("/api/user/import").file(file).header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.total").value(4))
        .andExpect(jsonPath("$.data.success").value(2))
        .andExpect(jsonPath("$.data.skipped").value(1))
        .andExpect(jsonPath("$.data.errors", hasSize(1)))
        .andExpect(jsonPath("$.data.errors[0].stockCode").value("ABC123"));

    mockMvc
        .perform(get("/api/user/favorites").header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.total").value(2));
  }

  @Test
  void userImportEndpointRejectsUnsupportedType() throws Exception {
    ensureUser(7503L, "import-type-user", "USER");
    String token = bearerToken(7503L);
    MockMultipartFile file =
        new MockMultipartFile(
            "file",
            "favorites.csv",
            "text/csv",
            "stockCode,stockName\n600519,Maotai".getBytes(StandardCharsets.UTF_8));

    mockMvc
        .perform(
            multipart("/api/user/import")
                .file(file)
                .param("type", "history")
                .header("Authorization", token))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value(400));
  }

  private String bearerToken(Long userId) {
    return "Bearer " + jwtUtil.generateToken(userId, "v2-test-" + userId);
  }

  private void ensureUser(Long userId, String username, String role) {
    if (userMapper.selectById(userId) != null) {
      return;
    }

    User user = new User();
    user.setId(userId);
    user.setUsername(username);
    user.setPassword("noop");
    user.setNickname(username);
    user.setRole(role);
    user.setCreateTime(LocalDateTime.now());
    user.setUpdateTime(LocalDateTime.now());
    userMapper.insert(user);
  }
}
