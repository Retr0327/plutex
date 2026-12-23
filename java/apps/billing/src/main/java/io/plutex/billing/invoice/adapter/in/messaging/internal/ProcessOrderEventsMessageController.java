package io.plutex.billing.invoice.adapter.in.messaging.internal;

import io.plutex.billing.invoice.usecase.port.in.WhenOrderCreatedCreateInvoiceReactor;
import io.plutex.billing.invoice.usecase.port.in.WhenOrderPaidMarkInvoiceAsPaidReactor;
import io.plutex.billing.order.entity.OrderEvents;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.message.controller.adapter.in.CoRMessageController;
import io.plutex.core.message.controller.adapter.in.MessageControllerException;
import java.util.Objects;

public class ProcessOrderEventsMessageController extends CoRMessageController<DomainEventData> {
  private final DomainEventMapper domainEventMapper;
  private final WhenOrderCreatedCreateInvoiceReactor whenOrderCreatedCreateInvoiceReactor;
  private final WhenOrderPaidMarkInvoiceAsPaidReactor whenOrderPaidMarkInvoiceAsPaidReactor;

  public ProcessOrderEventsMessageController(
      DomainEventMapper domainEventMapper,
      WhenOrderCreatedCreateInvoiceReactor whenOrderCreatedCreateInvoiceReactor,
      WhenOrderPaidMarkInvoiceAsPaidReactor whenOrderPaidMarkInvoiceAsPaidReactor) {
    this.domainEventMapper = Objects.requireNonNull(domainEventMapper);
    this.whenOrderCreatedCreateInvoiceReactor =
        Objects.requireNonNull(whenOrderCreatedCreateInvoiceReactor);
    this.whenOrderPaidMarkInvoiceAsPaidReactor =
        Objects.requireNonNull(whenOrderPaidMarkInvoiceAsPaidReactor);
  }

  @Override
  public void execute(DomainEventData message) {
    try {
      var input = DomainEventDataInput.create().setEvent(message);
      if (domainEventMapper.typeOf(OrderEvents.OrderCreated.class).equals(message.eventType())) {
        whenOrderCreatedCreateInvoiceReactor.execute(input);
        return;
      }

      if (domainEventMapper.typeOf(OrderEvents.OrderPaid.class).equals(message.eventType())) {
        whenOrderPaidMarkInvoiceAsPaidReactor.execute(input);
      }
    } catch (Exception e) {
      throw new MessageControllerException(e);
    }
  }
}
