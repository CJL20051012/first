package com.financial.assistant.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RadarDataVO {

  private List<String> dimensions;

  private List<Double> companyA;

  private List<Double> companyB;
}
