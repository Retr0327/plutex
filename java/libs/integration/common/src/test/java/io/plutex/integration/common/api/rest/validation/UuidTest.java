package io.plutex.integration.common.api.rest.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class UuidTest {
  private static final ValidatorFactory VALIDATOR_FACTORY =
      Validation.buildDefaultValidatorFactory();
  private final Validator validator = VALIDATOR_FACTORY.getValidator();

  @AfterAll
  static void closeValidatorFactory() {
    VALIDATOR_FACTORY.close();
  }

  @Test
  void validate_acceptsNull() {
    assertThat(validator.validate(new Request(null))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "550e8400-e29b-41d4-a716-446655440000",
        "ABCDEF01-ABCD-FEDC-0123-456789ABCDEF",
        "aBcDeF01-2345-6789-AbCd-eF0123456789"
      })
  void validate_acceptsHexadecimalUuidsRegardlessOfCaseVersionOrVariant(String value) {
    assertThat(validator.validate(new Request(value))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        " ",
        "550e8400e29b41d4a716446655440000",
        "550e840-0e29b-41d4-a716-446655440000",
        "550e8400-e29b-41d4-a716-44665544000",
        "550e8400-e29b-41d4-a716-4466554400000",
        "550e8400-e29b-41d4-a716-44665544000g",
        " 550e8400-e29b-41d4-a716-446655440000",
        "550e8400-e29b-41d4-a716-446655440000 "
      })
  void validate_reportsMalformedUuidsWithTheDefaultMessage(String value) {
    assertThat(validator.validate(new Request(value)))
        .extracting(ConstraintViolation::getMessage)
        .containsExactly("must be a valid UUID");
  }

  @Test
  void validate_reportsTheCustomMessageAsASingleViolation() {
    assertThat(validator.validate(new OrderRequest("invalid")))
        .extracting(ConstraintViolation::getMessage)
        .containsExactly("invalid order ID");
  }

  private record Request(@Uuid String id) {}

  private record OrderRequest(@Uuid(message = "invalid order ID") String id) {}
}
