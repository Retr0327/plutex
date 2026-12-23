package io.plutex.billing.order.adapter.in.rest.validation;

import io.plutex.billing.order.usecase.port.OrderStatusCode;
import io.plutex.integration.common.api.rest.validation.RequestEnumValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = RequestOrderStatusCode.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequestOrderStatusCode {
  OrderStatusCode[] anyOf() default {};

  String message() default "must be one of {accepted}";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  class Validator
      extends RequestEnumValidator<RequestOrderStatusCode, OrderStatusCode, OrderStatusCode> {
    @Override
    protected OrderStatusCode codeOf(OrderStatusCode status) {
      return status;
    }
  }
}
