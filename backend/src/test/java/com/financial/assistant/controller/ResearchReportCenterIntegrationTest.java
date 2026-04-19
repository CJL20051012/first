package com.financial.assistant.controller;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResearchReportCenterIntegrationTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @Autowired private JwtUtil jwtUtil;

  @Test
  void reportCenterFiltersByKeywordYearAndOwner() throws Exception {
    String ownerToken = bearerToken(7601L);
    String otherToken = bearerToken(7602L);

    saveReport(ownerToken, 2023, "2023 年度摘要");
    saveReport(ownerToken, 2024, "2024 年度摘要");

    mockMvc
        .perform(
            get("/api/research/reports")
                .header("Authorization", ownerToken)
                .param("keyword", "600519")
                .param("year", "2024")
                .param("page", "1")
                .param("size", "6"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.page").value(1))
        .andExpect(jsonPath("$.data.size").value(6))
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records[0].stockCode").value("600519"))
        .andExpect(jsonPath("$.data.records[0].year").value(2024))
        .andExpect(jsonPath("$.data.records[0].summary").value("2024 年度摘要"));

    mockMvc
        .perform(
            get("/api/research/reports")
                .header("Authorization", ownerToken)
                .param("year", "2023")
                .param("page", "0")
                .param("size", "200"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.page").value(1))
        .andExpect(jsonPath("$.data.size").value(100))
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records[0].year").value(2023));

    mockMvc
        .perform(get("/api/research/reports").header("Authorization", otherToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.total").value(0));

    mockMvc
        .perform(get("/api/research/reports").param("page", "1").param("size", "6"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(401));
  }

  @Test
  void savingSameUserStockAndYearUpdatesExistingSnapshot() throws Exception {
    String ownerToken = bearerToken(7611L);
    String otherToken = bearerToken(7612L);

    saveReport(ownerToken, 2024, "初始摘要");
    saveReport(ownerToken, 2024, "更新后的摘要");
    saveReport(otherToken, 2024, "另一个用户的摘要");

    mockMvc
        .perform(
            get("/api/research/reports")
                .header("Authorization", ownerToken)
                .param("keyword", "600519")
                .param("year", "2024")
                .param("page", "1")
                .param("size", "6"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records[0].summary").value("更新后的摘要"));

    mockMvc
        .perform(
            get("/api/research/reports")
                .header("Authorization", otherToken)
                .param("keyword", "600519")
                .param("year", "2024"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records[0].summary").value("另一个用户的摘要"));
  }

  @Test
  void reportCenterSupportsYearSortingAndRecentFilter() throws Exception {
    String token = bearerToken(7621L);

    saveReport(token, 2023, "2023 年摘要");
    saveReport(token, 2025, "2025 年摘要");

    mockMvc
        .perform(
            get("/api/research/reports")
                .header("Authorization", token)
                .param("keyword", "600519")
                .param("sort", "year_asc")
                .param("recentDays", "30"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.total").value(2))
        .andExpect(jsonPath("$.data.records[0].year").value(2023));

    mockMvc
        .perform(
            get("/api/research/reports")
                .header("Authorization", token)
                .param("keyword", "600519")
                .param("sort", "year_desc")
                .param("recentDays", "30"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.records[0].year").value(2025));
  }

  @Test
  void researchNoteCanBeReadAndSavedFromReportWorkflow() throws Exception {
    String token = bearerToken(7631L);

    mockMvc
        .perform(get("/api/research/note/600519").header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.stockCode").value("600519"))
        .andExpect(jsonPath("$.data.researchStatus").value("watching"))
        .andExpect(jsonPath("$.data.note").value(""));

    String body =
        objectMapper.writeValueAsString(
            Map.of(
                "stockCode",
                "600519",
                "tags",
                "白酒,现金流",
                "note",
                "复核渠道库存",
                "researchStatus",
                "validating"));

    mockMvc
        .perform(
            post("/api/research/note")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200));

    mockMvc
        .perform(get("/api/research/note/600519").header("Authorization", token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.tags").value("白酒,现金流"))
        .andExpect(jsonPath("$.data.note").value("复核渠道库存"))
        .andExpect(jsonPath("$.data.researchStatus").value("validating"));
  }

  @Test
  void researchDraftsRequireLogin() throws Exception {
    mockMvc
        .perform(get("/api/research/drafts").param("page", "1").param("size", "10"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(401));
  }

  @Test
  void researchDraftCrudFlowIsScopedToCurrentUser() throws Exception {
    String ownerToken = bearerToken(7641L);
    String otherToken = bearerToken(7642L);
    String createBody =
        objectMapper.writeValueAsString(
            Map.of(
                "title", "Draft One",
                "stockCode", "600519",
                "content", "Initial content",
                "source", "manual"));

    String createResponse =
        mockMvc
            .perform(
                post("/api/research/drafts")
                    .header("Authorization", ownerToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.title").value("Draft One"))
            .andExpect(jsonPath("$.data.stockCode").value("600519"))
            .andExpect(jsonPath("$.data.status").value("draft"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    long draftId = objectMapper.readTree(createResponse).path("data").path("id").asLong();

    mockMvc
        .perform(
            get("/api/research/drafts")
                .header("Authorization", ownerToken)
                .param("page", "1")
                .param("size", "6"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records[0].id").value(draftId))
        .andExpect(jsonPath("$.data.records[0].title").value("Draft One"));

    mockMvc
        .perform(get("/api/research/drafts/{id}", draftId).header("Authorization", ownerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.id").value(draftId))
        .andExpect(jsonPath("$.data.content").value("Initial content"));

    mockMvc
        .perform(get("/api/research/drafts/{id}", draftId).header("Authorization", otherToken))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value(404));

    String updateBody =
        objectMapper.writeValueAsString(
            Map.of(
                "title", "Draft One Updated",
                "stockCode", "600519",
                "content", "Updated content",
                "source", "manual"));

    mockMvc
        .perform(
            put("/api/research/drafts/{id}", draftId)
                .header("Authorization", ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200));

    mockMvc
        .perform(get("/api/research/drafts/{id}", draftId).header("Authorization", ownerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.title").value("Draft One Updated"))
        .andExpect(jsonPath("$.data.content").value("Updated content"));

    mockMvc
        .perform(
            put("/api/research/drafts/{id}", draftId)
                .header("Authorization", otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateBody))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value(404));

    mockMvc
        .perform(delete("/api/research/drafts/{id}", draftId).header("Authorization", ownerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200));

    mockMvc
        .perform(get("/api/research/drafts/{id}", draftId).header("Authorization", ownerToken))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value(404));

    mockMvc
        .perform(
            get("/api/research/drafts")
                .header("Authorization", ownerToken)
                .param("page", "1")
                .param("size", "6"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.total").value(0));
  }

  @Test
  void generatedReportUsesReadableChineseContent() throws Exception {
    mockMvc
        .perform(get("/api/research/report/600519").param("year", "2024"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.summary").value(org.hamcrest.Matchers.containsString("年报显示")))
        .andExpect(jsonPath("$.data.financialHighlights").value(org.hamcrest.Matchers.containsString("盈利能力")))
        .andExpect(jsonPath("$.data.aiAnalysisBlocks.length()", greaterThanOrEqualTo(1)))
        .andExpect(jsonPath("$.data.dataQualityWarnings").isArray());
  }

  private void saveReport(String token, int year, String summary) throws Exception {
    ResearchReport report =
        new ResearchReport(
            summary,
            "公司概况",
            "财务亮点",
            "成长性分析",
            "现金流分析",
            "风险提示",
            "AI 总结");
    String body =
        objectMapper.writeValueAsString(
            Map.of("stockCode", "600519", "year", year, "report", report));

    mockMvc
        .perform(
            post("/api/research/report/save")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200));
  }

  private String bearerToken(Long userId) {
    return "Bearer " + jwtUtil.generateToken(userId, "report-center-test-" + userId);
  }
}
