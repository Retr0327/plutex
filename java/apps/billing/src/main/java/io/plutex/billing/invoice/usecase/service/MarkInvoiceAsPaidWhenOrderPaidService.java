package io.plutex.billing.invoice.usecase.service;

import io.plutex.billing.invoice.usecase.port.InvoiceStatusCode;
import io.plutex.billing.invoice.usecase.port.in.UpdateInvoiceUseCase;
import io.plutex.billing.invoice.usecase.port.in.WhenOrderPaidMarkInvoiceAsPaidReactor;
import io.plutex.billing.order.entity.OrderEvents;
import io.plutex.core.dbc.Contract;
import io.plutex.core.ddd.model.InternalDomainEvent;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import java.util.Objects;

public class MarkInvoiceAsPaidWhenOrderPaidService
    implements WhenOrderPaidMarkInvoiceAsPaidReactor {
  private final DomainEventMapper domainEventMapper;
  private final UpdateInvoiceUseCase updateInvoiceUseCase;

  public MarkInvoiceAsPaidWhenOrderPaidService(
      DomainEventMapper domainEventMapper, UpdateInvoiceUseCase updateInvoiceUseCase) {
    this.domainEventMapper = Objects.requireNonNull(domainEventMapper);
    this.updateInvoiceUseCase = Objects.requireNonNull(updateInvoiceUseCase);
  }

  @Override
  public WhenOrderPaidMarkInvoiceAsPaidReactorOutput execute(DomainEventDataInput input) {
    Contract.requireNotNull("input", input);
    Contract.requireNotNull("event", input.getEvent());

    var output = WhenOrderPaidMarkInvoiceAsPaidReactorOutput.create();
    try {
      InternalDomainEvent event = domainEventMapper.toDomain(input.getEvent());
      if (!(event instanceof OrderEvents.OrderPaid orderPaid)) {
        return output.ignore();
      }

      var updateInput = new UpdateInvoiceUseCase.UpdateInvoiceInput();
      var updateOutput =
          updateInvoiceUseCase.execute(
              updateInput
                  .setOrderId(orderPaid.orderId().toString())
                  .setStatus(InvoiceStatusCode.PAID));
      if (updateOutput.isFailure()) {
        throw new UseCaseFailureException(updateOutput.getMessage());
      }
      return output.succeed();
    } catch (Exception e) {
      throw e instanceof UseCaseFailureException failure ? failure : new UseCaseFailureException(e);
    }
  }
}
