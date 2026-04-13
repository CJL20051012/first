package com.financial.assistant.controller;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.dto.ResearchReport;
import com.financial.assistant.util.JwtUtil;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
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
  }

  @Test
  void userFavoritesAndHistoryReturnPagedResultsWithLegacyDefaults() throws Exception {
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

  private String bearerToken(Long userId) {
    return "Bearer " + jwtUtil.generateToken(userId, "v2-test-" + userId);
  }
}
