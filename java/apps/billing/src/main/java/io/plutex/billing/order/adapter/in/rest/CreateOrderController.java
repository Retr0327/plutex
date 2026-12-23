package io.plutex.billing.order.adapter.in.rest;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.plutex.billing.common.adapter.in.rest.BillingApiErrorCode;
import io.plutex.billing.common.adapter.in.rest.BillingApiPaths;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.GetOrderUseCase;
import io.plutex.integration.common.api.rest.ApiError;
import io.plutex.integration.common.api.rest.ApiErrorCode;
import io.plutex.integration.common.api.rest.CommonApiErrorCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CreateOrderController {
  private final CreateOrderUseCase createOrderUseCase;
  private final GetOrderUseCase getOrderUseCase;

  public CreateOrderController(
      CreateOrderUseCase createOrderUseCase, GetOrderUseCase getOrderUseCase) {
    this.createOrderUseCase = Objects.requireNonNull(createOrderUseCase);
    this.getOrderUseCase = Objects.requireNonNull(getOrderUseCase);
  }

  @PostMapping(
      path = BillingApiPaths.Orders.CREATE,
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<?> create(@Valid @RequestBody CreateOrderRequest req) {
    try {
      List<CreateOrderUseCase.CreateOrderInput.OrderItemInput> orderItemsDto =
          Objects.isNull(req.items())
              ? null
              : req.items().stream()
                  .map(
                      item ->
                          new CreateOrderUseCase.CreateOrderInput.OrderItemInput()
                              .setProductName(item.productName())
                              .setQuantity(item.quantity())
                              .setUnitPrice(item.unitPrice()))
                  .collect(Collectors.toList());

      var createOutput =
          createOrderUseCase.execute(
              new CreateOrderUseCase.CreateOrderInput()
                  .setCustomerName(req.customerName())
                  .setItems(orderItemsDto));
      if (createOutput.isFailure()) {
        ApiErrorCode code = CommonApiErrorCode.CONFLICT;
        return ResponseEntity.status(code.httpStatus()).body(ApiError.create(code));
      }

      // CQRS demo: fetches order by returned ID. In prod, return empty 200 OK.
      String createdOrderId = createOutput.getId();
      var getInput = new GetOrderUseCase.GetOrderInput();
      var getOutput = getOrderUseCase.execute(getInput.setOrderId(createdOrderId));
      if (getOutput.isFailure()) {
        BillingApiErrorCode code = BillingApiErrorCode.ORDER_NOT_FOUND;
        return ResponseEntity.status(code.httpStatus()).body(ApiError.create(code));
      }
      return ResponseEntity.ok(GetOrderPresenter.present(getOutput.getDto()));
    } catch (RuntimeException e) {
      CommonApiErrorCode code = CommonApiErrorCode.INTERNAL_SERVER_ERROR;
      return ResponseEntity.status(code.httpStatus()).body(ApiError.create(code));
    }
  }

  public record CreateOrderRequest(
      @NotBlank(message = "customerName must not be blank") @JsonProperty("customerName")
          String customerName,
      @NotNull(message = "items must not be null")
          @Size(max = 5, message = "items must contain at most 5 items")
          @JsonProperty("items")
          List<@NotNull(message = "items must not contain null") @Valid OrderItemRequest> items) {

    public record OrderItemRequest(
        @NotBlank(message = "productName must not be blank") @JsonProperty("productName")
            String productName,
        @NotNull(message = "quantity must not be null")
            @Min(value = 1, message = "quantity must be greater than 0")
            @JsonProperty("quantity")
            Integer quantity,
        @NotNull(message = "unitPrice must not be null")
            @Min(value = 0, message = "unitPrice must be greater than or equal to 0")
            @JsonProperty("unitPrice")
            Long unitPrice) {}
  }

  public record CreateOrderResponse(
      String id,
      String customerName,
      Integer status,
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
