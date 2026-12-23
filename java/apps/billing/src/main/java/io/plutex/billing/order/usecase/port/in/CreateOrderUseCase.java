package io.plutex.billing.order.usecase.port.in;

import io.plutex.core.ddd.cqrs.usecase.command.Command;
import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.Input;
import java.util.List;

public interface CreateOrderUseCase
    extends Command<CreateOrderUseCase.CreateOrderInput, CreateOrderUseCase.CreateOrderOutput> {
  class CreateOrderInput implements Input {
    private String customerName;
    private List<OrderItemInput> items;

    public String getCustomerName() {
      return customerName;
    }

    public CreateOrderInput setCustomerName(String customerName) {
      this.customerName = customerName;
      return this;
    }

    public List<OrderItemInput> getItems() {
      return items;
    }

    public CreateOrderInput setItems(List<OrderItemInput> items) {
      this.items = items;
      return this;
    }

    public static class OrderItemInput {
      private String productName;
      private Integer quantity;
      private Long unitPrice;

      public String getProductName() {
        return productName;
      }

      public OrderItemInput setProductName(String productName) {
        this.productName = productName;
        return this;
      }

      public Integer getQuantity() {
        return quantity;
      }

      public OrderItemInput setQuantity(Integer quantity) {
        this.quantity = quantity;
        return this;
      }

      public Long getUnitPrice() {
        return unitPrice;
      }

      public OrderItemInput setUnitPrice(Long unitPrice) {
        this.unitPrice = unitPrice;
        return this;
      }
    }
  }

  class CreateOrderOutput extends DefaultOutput<CreateOrderOutput, OrderUseCaseErrorCode> {
    public static CreateOrderOutput create() {
      return new CreateOrderOutput();
    }
  }
}
