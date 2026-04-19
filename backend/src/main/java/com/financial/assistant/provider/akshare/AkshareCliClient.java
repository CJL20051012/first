package com.financial.assistant.provider.akshare;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.assistant.common.BusinessException;
import com.financial.assistant.common.ErrorKeys;
import com.financial.assistant.config.AkshareProperties;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AkshareCliClient {

  private final AkshareProperties properties;
  private final ObjectMapper objectMapper;

  public AkshareCliClient(AkshareProperties properties, ObjectMapper objectMapper) {
    this.properties = properties;
    this.objectMapper = objectMapper;
  }

  public List<StockBasicPayload> fetchStockBasics(List<String> watchlist) {
    List<String> arguments = new ArrayList<>(List.of("stock-basics"));
    if (!watchlist.isEmpty()) {
      arguments.add("--watchlist");
      arguments.add(String.join(",", watchlist));
    }
    return run(arguments, new TypeReference<>() {});
  }

  public List<QuotePayload> fetchQuotes(List<String> watchlist) {
    List<String> arguments = new ArrayList<>(List.of("quotes"));
    if (!watchlist.isEmpty()) {
      arguments.add("--watchlist");
      arguments.add(String.join(",", watchlist));
    }
    return run(arguments, new TypeReference<>() {});
  }

  public List<FinancialPayload> fetchFinancialReports(String code, int years) {
    return run(
        List.of("financials", "--symbol", AshareCodeUtils.toSymbol(code), "--years", String.valueOf(years)),
        new TypeReference<>() {});
  }

  public List<MarketIndexPayload> fetchMarketIndices() {
    return run(List.of("market-indices"), new TypeReference<>() {});
  }

  public List<SectorHotPayload> fetchHotSectors() {
    return run(List.of("hot-sectors"), new TypeReference<>() {});
  }

  public List<FinancialNewsPayload> fetchFinancialNews() {
    return run(List.of("financial-news"), new TypeReference<>() {});
  }

  public void ensureConfigured() {
    if (properties.getPythonCommand() == null || properties.getPythonCommand().isBlank()) {
      throw new BusinessException(
          500, ErrorKeys.EXTERNAL_SERVICE_ERROR, "AKShare python command is not configured");
    }
  }

  private <T> T run(List<String> arguments, TypeReference<T> typeReference) {
    ensureConfigured();

    Path outputFile = null;
    try {
      outputFile = Files.createTempFile("akshare-sync-", ".json");

      List<String> command = new ArrayList<>();
      command.add(properties.getPythonCommand());
      command.add(properties.getScriptPath());
      command.addAll(arguments);
      command.add("--output");
      command.add(outputFile.toString());

      ProcessBuilder processBuilder = new ProcessBuilder(command);
      processBuilder.redirectErrorStream(false);
      processBuilder.environment().put("PYTHONIOENCODING", "utf-8");
      processBuilder.environment().put("NO_PROXY", "*");
      processBuilder.environment().put("no_proxy", "*");
      clearProxy(processBuilder, "HTTP_PROXY");
      clearProxy(processBuilder, "HTTPS_PROXY");
      clearProxy(processBuilder, "ALL_PROXY");
      clearProxy(processBuilder, "http_proxy");
      clearProxy(processBuilder, "https_proxy");
      clearProxy(processBuilder, "all_proxy");

      Process process = processBuilder.start();
      boolean finished =
          process.waitFor(Duration.ofMillis(properties.getTimeoutMillis()).toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
      if (!finished) {
        process.destroyForcibly();
        throw new BusinessException(
            504, ErrorKeys.EXTERNAL_SERVICE_ERROR, "AKShare sync script timed out");
      }

      String stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
      String stderr = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8).trim();
      if (process.exitValue() != 0) {
        log.warn("AKShare script failed. stdout={}, stderr={}", stdout, stderr);
        throw new BusinessException(
            502,
            ErrorKeys.EXTERNAL_SERVICE_ERROR,
            "AKShare sync failed" + (stderr.isBlank() ? "" : ": " + stderr));
      }

      String payload = Files.readString(outputFile, StandardCharsets.UTF_8);
      return objectMapper.readValue(payload, typeReference);
    } catch (IOException exception) {
      log.warn("Failed to execute AKShare script", exception);
      throw new BusinessException(
          502, ErrorKeys.EXTERNAL_SERVICE_ERROR, "Failed to execute AKShare sync script");
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new BusinessException(
          500, ErrorKeys.EXTERNAL_SERVICE_ERROR, "AKShare sync was interrupted");
    } finally {
      if (outputFile != null) {
        try {
          Files.deleteIfExists(outputFile);
        } catch (IOException ignored) {
          log.debug("Unable to delete temporary AKShare output file {}", outputFile);
        }
      }
    }
  }

  private void clearProxy(ProcessBuilder processBuilder, String key) {
    processBuilder.environment().remove(key);
    processBuilder.environment().put(key, "");
  }

  public record StockBasicPayload(
      String code,
      String name,
      String companyFullName,
      String industry,
      String market,
      String exchange,
      String listingDate,
      String website,
      String area,
      String city,
      String tsCode) {}

  public record QuotePayload(
      String code,
      String tsCode,
      String tradeDate,
      Double closePrice,
      Double changePercent,
      Double pe,
      Double pb,
      Double marketValue) {}

  public record FinancialPayload(
      String code,
      String tsCode,
      Integer year,
      String reportDate,
      String announcementDate,
      Double revenue,
      Double netProfit,
      Double grossMargin,
      Double roe,
      Double debtRatio,
      Double operatingCashFlow,
      Double yoyRevenue,
      Double yoyNetProfit) {}

  public record MarketIndexPayload(
      String code,
      String name,
      Double point,
      Double changeAmount,
      Double changePercent,
      Double volume,
      Double amount,
      String updateTime) {}

  public record SectorHotPayload(
      String sectorName,
      Double changePercent,
      Double turnoverAmount,
      String leadingStock,
      Integer stockCount,
      String tradeDate) {}

  public record FinancialNewsPayload(
      String title, String content, String source, String publishTime, String url) {}
}
