package io.plutex.billing.order.adapter.in.rest;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.plutex.billing.common.adapter.in.rest.BillingApiErrorCode;
import io.plutex.billing.common.adapter.in.rest.BillingApiPaths;
import io.plutex.billing.order.adapter.in.rest.validation.RequestOrderStatusCode;
import io.plutex.billing.order.usecase.port.OrderStatusCode;
import io.plutex.billing.order.usecase.port.in.OrderUseCaseErrorCode;
import io.plutex.billing.order.usecase.port.in.UpdateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.UpdateOrderUseCase.UpdateOrderInput;
import io.plutex.integration.common.api.rest.ApiError;
import io.plutex.integration.common.api.rest.ApiErrorCode;
import io.plutex.integration.common.api.rest.CommonApiErrorCode;
import io.plutex.integration.common.api.rest.validation.Uuid;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Objects;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UpdateOrderController {
  private final UpdateOrderUseCase updateOrderUseCase;

  public UpdateOrderController(UpdateOrderUseCase updateOrderUseCase) {
    this.updateOrderUseCase = Objects.requireNonNull(updateOrderUseCase);
  }

  @PutMapping(
      path = BillingApiPaths.Orders.UPDATE,
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<?> update(
      @Valid @ModelAttribute UpdateOrderPath path, @Valid @RequestBody UpdateOrderRequest req) {
    try {
      var input = new UpdateOrderInput();
      var output =
          updateOrderUseCase.execute(input.setOrderId(path.orderId()).setStatus(req.status()));
      if (output.isSuccess()) {
        return ResponseEntity.noContent().build();
      }
      ApiErrorCode code =
          output.getErrorCode() == OrderUseCaseErrorCode.ORDER_NOT_FOUND
              ? BillingApiErrorCode.ORDER_NOT_FOUND
              : CommonApiErrorCode.CONFLICT;
      return ResponseEntity.status(code.httpStatus()).body(ApiError.create(code));
    } catch (RuntimeException e) {
      CommonApiErrorCode code = CommonApiErrorCode.INTERNAL_SERVER_ERROR;
      return ResponseEntity.status(code.httpStatus()).body(ApiError.create(code));
    }
  }

  public record UpdateOrderPath(
      @NotBlank(message = "orderId must not be blank")
          @Uuid(message = "orderId must be a valid UUID")
          @JsonProperty("orderId")
          String orderId) {}

  public record UpdateOrderRequest(
      @NotNull(message = "status must not be null")
          @RequestOrderStatusCode(
              anyOf = {OrderStatusCode.PAID, OrderStatusCode.CANCELLED},
              message = "status must be one of 2 (PAID) or 3 (CANCELLED)")
          @JsonProperty("status")
          OrderStatusCode status) {}
}
