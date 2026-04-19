package com.financial.assistant.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.financial.assistant.dto.AIInterpretRequest;
import com.financial.assistant.dto.CompareRequest;
import com.financial.assistant.dto.FavoriteRequest;
import com.financial.assistant.dto.LoginRequest;
import com.financial.assistant.dto.ResearchDraftRequest;
import com.financial.assistant.dto.UserPreferenceRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class InputValidationPropertyTest {

  private static ValidatorFactory validatorFactory;
  private static Validator validator;

  @BeforeAll
  static void setUpValidator() {
    validatorFactory = Validation.buildDefaultValidatorFactory();
    validator = validatorFactory.getValidator();
  }

  @AfterAll
  static void closeValidator() {
    validatorFactory.close();
  }

  @Test
  void loginRequestRejectsTooLongUsername() {
    Set<ConstraintViolation<LoginRequest>> violations =
        validator.validate(new LoginRequest("a".repeat(51), "validPassword"));

    assertThat(violations)
        .anyMatch(violation -> violation.getPropertyPath().toString().equals("username"));
  }

  @Test
  void favoriteRequestRejectsInvalidStockCode() {
    Set<ConstraintViolation<FavoriteRequest>> violations =
        validator.validate(new FavoriteRequest("ABC", "贵州茅台"));

    assertThat(violations)
        .anyMatch(violation -> violation.getPropertyPath().toString().equals("stockCode"));
  }

  @Test
  void compareRequestRejectsBlankValues() {
    Set<ConstraintViolation<CompareRequest>> violations =
        validator.validate(new CompareRequest("", ""));

    assertThat(violations).hasSizeGreaterThanOrEqualTo(2);
  }

  @Test
  void aiInterpretRequestRequiresReasonableYearAndCode() {
    Set<ConstraintViolation<AIInterpretRequest>> violations =
        validator.validate(new AIInterpretRequest("12345", 1999));

    assertThat(violations)
        .anyMatch(violation -> violation.getPropertyPath().toString().equals("stockCode"));
    assertThat(violations)
        .anyMatch(violation -> violation.getPropertyPath().toString().equals("year"));
  }

  @Test
  void userPreferenceRequestRejectsUnsupportedChartPreference() {
    Set<ConstraintViolation<UserPreferenceRequest>> violations =
        validator.validate(new UserPreferenceRequest(Boolean.TRUE, "pie"));

    assertThat(violations)
        .anyMatch(violation -> violation.getPropertyPath().toString().equals("chartPreference"));
  }

  @Test
  void researchDraftRequestRejectsBlankTitleAndInvalidStockCode() {
    Set<ConstraintViolation<ResearchDraftRequest>> violations =
        validator.validate(new ResearchDraftRequest("", "ABC123", "content", "manual"));

    assertThat(violations)
        .anyMatch(violation -> violation.getPropertyPath().toString().equals("title"));
    assertThat(violations)
        .anyMatch(violation -> violation.getPropertyPath().toString().equals("stockCode"));
  }
}
