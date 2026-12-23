package io.plutex.billing.invoice.usecase.service;

import io.plutex.billing.invoice.usecase.port.in.CreateInvoiceUseCase;
import io.plutex.billing.invoice.usecase.port.in.WhenOrderCreatedCreateInvoiceReactor;
import io.plutex.billing.order.entity.OrderEvents;
import io.plutex.core.dbc.Contract;
import io.plutex.core.ddd.model.InternalDomainEvent;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import java.util.Objects;

public class CreateInvoiceWhenOrderCreated implements WhenOrderCreatedCreateInvoiceReactor {
  private final DomainEventMapper domainEventMapper;
  private final CreateInvoiceUseCase createInvoiceUseCase;

  public CreateInvoiceWhenOrderCreated(
      DomainEventMapper domainEventMapper, CreateInvoiceUseCase createInvoiceUseCase) {
    this.domainEventMapper = Objects.requireNonNull(domainEventMapper);
    this.createInvoiceUseCase = Objects.requireNonNull(createInvoiceUseCase);
  }

  @Override
  public WhenOrderCreatedCreateInvoiceReactorOutput execute(DomainEventDataInput input) {
    Contract.requireNotNull("input", input);
    Contract.requireNotNull("event", input.getEvent());

    var output = WhenOrderCreatedCreateInvoiceReactorOutput.create();
    try {
      InternalDomainEvent event = domainEventMapper.toDomain(input.getEvent());
      if (!(event instanceof OrderEvents.OrderCreated orderCreated)) {
        return output.ignore();
      }

      var createInput =
          new CreateInvoiceUseCase.CreateInvoiceInput()
              .setOrderId(orderCreated.orderId().value())
              .setTotalAmount(orderCreated.totalAmount().value());

      var createOutput = createInvoiceUseCase.execute(createInput);
      if (createOutput.isFailure()) {
        throw new UseCaseFailureException(createOutput.getMessage());
      }

      return output.succeed();
    } catch (Exception e) {
      throw e instanceof UseCaseFailureException failure ? failure : new UseCaseFailureException(e);
    }
  }
}
