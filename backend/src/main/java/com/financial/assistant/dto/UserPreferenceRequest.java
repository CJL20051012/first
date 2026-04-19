package com.financial.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPreferenceRequest {

  @NotNull(message = "compactMode is required")
  private Boolean compactMode;

  @NotBlank(message = "chartPreference is required")
  @Pattern(regexp = "^(line|bar)$", message = "chartPreference must be one of: line, bar")
  private String chartPreference;
}
