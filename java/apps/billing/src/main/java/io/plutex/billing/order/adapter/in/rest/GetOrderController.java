package io.plutex.billing.order.adapter.in.rest;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.plutex.billing.common.adapter.in.rest.BillingApiErrorCode;
import io.plutex.billing.common.adapter.in.rest.BillingApiPaths;
import io.plutex.billing.order.usecase.port.in.GetOrderUseCase;
import io.plutex.core.ddd.usecase.port.in.interactor.ExitCode;
import io.plutex.integration.common.api.rest.ApiError;
import io.plutex.integration.common.api.rest.CommonApiErrorCode;
import io.plutex.integration.common.api.rest.validation.Uuid;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Objects;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GetOrderController {
  private final GetOrderUseCase getOrderUseCase;

  public GetOrderController(GetOrderUseCase getOrderUseCase) {
    this.getOrderUseCase = Objects.requireNonNull(getOrderUseCase);
  }

  @GetMapping(path = BillingApiPaths.Orders.GET, produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<?> get(@Valid @ModelAttribute GetOrderPath request) {
    try {
      var input = new GetOrderUseCase.GetOrderInput();
      var output = getOrderUseCase.execute(input.setOrderId(request.orderId()));
      if (output.getExitCode() != ExitCode.SUCCESS) {
        BillingApiErrorCode code = BillingApiErrorCode.ORDER_NOT_FOUND;
        return ResponseEntity.status(code.httpStatus()).body(ApiError.create(code));
      }

      return ResponseEntity.ok(GetOrderPresenter.present(output.getDto()));
    } catch (RuntimeException e) {
      CommonApiErrorCode code = CommonApiErrorCode.INTERNAL_SERVER_ERROR;
      return ResponseEntity.status(code.httpStatus()).body(ApiError.create(code));
    }
  }

  public record GetOrderPath(
      @NotBlank(message = "orderId must not be blank")
          @Uuid(message = "orderId must be a valid UUID")
          @JsonProperty("orderId")
          String orderId) {}

  public record GetOrderResponse(
      String id,
      String customerName,
      Integer status,
      long version,
      Long updatedAt,
      Long createdAt,
      List<OrderItemResponse> items) {

    public record OrderItemResponse(
        Long id,
        String productName,
        Integer quantity,
        Long unitPrice,
        Long updatedAt,
        Long createdAt) {}
  }
}
