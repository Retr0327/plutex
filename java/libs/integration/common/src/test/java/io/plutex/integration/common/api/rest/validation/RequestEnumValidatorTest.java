package io.plutex.integration.common.api.rest.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Payload;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RequestEnumValidatorTest {
  private static final ValidatorFactory VALIDATOR_FACTORY =
      Validation.buildDefaultValidatorFactory();
  private final Validator validator = VALIDATOR_FACTORY.getValidator();

  @AfterAll
  static void closeValidatorFactory() {
    VALIDATOR_FACTORY.close();
  }

  @Test
  void isValid_acceptsAllEnumCodesWhenAnyOfIsEmpty() {
    for (int code : List.of(10, 20, 30)) {
      assertThat(validator.validate(new Request(code))).isEmpty();
    }
  }

  @Test
  void isValid_reportsAllEnumCodesForAnUnknownValue() {
    assertThat(validator.validate(new Request(0)))
        .extracting(ConstraintViolation::getMessage)
        .containsExactly("must be one of [10, 20, 30]");
  }

  @Test
  void isValid_acceptsTheCodesSelectedByAnyOf() {
    assertThat(validator.validate(new RestrictedRequest(30))).isEmpty();
    assertThat(validator.validate(new RestrictedRequest(10))).isEmpty();
  }

  @Test
  void isValid_reportsDistinctCodesInAnyOfOrderForAnExcludedValue() {
    assertThat(validator.validate(new RestrictedRequest(20)))
        .extracting(ConstraintViolation::getMessage)
        .containsExactly("must be one of [30, 10]");
  }

  @Test
  void isValid_acceptsNull() {
    assertThat(validator.validate(new RestrictedRequest(null))).isEmpty();
  }

  @Test
  void initialize_rejectsAnnotationsWithoutAnyOf() {
    var statusValidator = new StatusValidator<Retention>();
    Retention annotation = StatusCode.class.getAnnotation(Retention.class);

    assertThatThrownBy(() -> statusValidator.initialize(annotation))
        .isInstanceOf(IllegalStateException.class)
        .hasCauseInstanceOf(NoSuchMethodException.class);
  }

  @ParameterizedTest
  @ValueSource(classes = {SingleStatus.class, TextCodes.class})
  void initialize_requiresAnyOfToReturnAnEnumArray(Class<? extends Annotation> type) {
    var statusValidator = new StatusValidator<Annotation>();
    Annotation annotation = InvalidSelections.class.getAnnotation(type);

    assertThatThrownBy(() -> statusValidator.initialize(annotation))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("anyOf() must return an enum array");
  }

  private record Request(@StatusCode Integer status) {}

  private record RestrictedRequest(
      @StatusCode(anyOf = {Status.ARCHIVED, Status.DRAFT, Status.ARCHIVED}) Integer status) {}

  public enum Status {
    DRAFT(10),
    ACTIVE(20),
    ARCHIVED(30);

    private final int code;

    Status(int code) {
      this.code = code;
    }
  }

  @Target(ElementType.FIELD)
  @Retention(RetentionPolicy.RUNTIME)
  @Constraint(validatedBy = StatusCode.Validator.class)
  public @interface StatusCode {
    Status[] anyOf() default {};

    String message() default "must be one of {accepted}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator extends StatusValidator<StatusCode> {}
  }

  static class StatusValidator<A extends Annotation>
      extends RequestEnumValidator<A, Status, Integer> {
    @Override
    protected Integer codeOf(Status status) {
      return status.code;
    }
  }

  @Retention(RetentionPolicy.RUNTIME)
  private @interface SingleStatus {
    Status anyOf();
  }

  @Retention(RetentionPolicy.RUNTIME)
  private @interface TextCodes {
    String[] anyOf();
  }

  @SingleStatus(anyOf = Status.DRAFT)
  @TextCodes(anyOf = {"draft"})
  private static class InvalidSelections {}
}
