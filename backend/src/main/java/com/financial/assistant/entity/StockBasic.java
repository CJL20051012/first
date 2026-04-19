package com.financial.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_stock_basic")
public class StockBasic {

  @TableId(type = IdType.AUTO)
  private Long id;

  private String tsCode;

  private String code;

  private String name;

  private String companyFullName;

  private String area;

  private String city;

  private String industry;

  private String market;

  private String exchange;

  private String listingDate;

  private String website;

  @TableField(exist = false)
  private Double change;

  @TableField(exist = false)
  private Double price;

  @TableField(exist = false)
  private Double pe;

  @TableField(exist = false)
  private Double pb;

  @TableField(exist = false)
  private String marketCap;

  @TableField(exist = false)
  private Double roe;

  @TableField(exist = false)
  private Double debtRatio;

  @TableField(exist = false)
  private Double yoyRevenue;

  @TableField(exist = false)
  private Double yoyNetProfit;

  @TableField(exist = false)
  private Double factorScore;

  @TableField(exist = false)
  private Double score;

  @TableField(exist = false)
  private Double profitabilityScore;

  @TableField(exist = false)
  private Double growthScore;

  @TableField(exist = false)
  private Double solvencyScore;

  @TableField(exist = false)
  private Double valuationScore;

  @TableField(exist = false)
  private Double cashflowScore;

  @TableField(exist = false)
  private Double dataCompleteness;

  @TableField(exist = false)
  private String factorSummary;

  @TableField(exist = false)
  private Map<String, String> metricExplanations;

  @TableField(exist = false)
  private List<String> missingFields;

  public StockBasic(
      Long id, String code, String name, String industry, String listingDate, String marketCap) {
    this.id = id;
    this.code = code;
    this.name = name;
    this.industry = industry;
    this.listingDate = listingDate;
    this.marketCap = marketCap;
  }
}
