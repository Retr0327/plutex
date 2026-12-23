package io.plutex.billing.invoice.adapter.in.messaging.internal;

import io.plutex.billing.invoice.entity.InvoiceEvents;
import io.plutex.billing.invoice.usecase.port.in.WhenInvoiceCreatedPublishRecordChangedNotifier;
import io.plutex.billing.invoice.usecase.port.in.WhenInvoicePaidPublishRecordChangedNotifier;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.message.controller.adapter.in.MessageController;
import io.plutex.core.message.controller.adapter.in.MessageControllerException;
import java.util.Objects;

public class PublishRecordChangedToAuditBcMessageController
    implements MessageController<DomainEventData> {
  private final DomainEventMapper domainEventMapper;
  private final WhenInvoiceCreatedPublishRecordChangedNotifier
      whenInvoiceCreatedPublishRecordChangedNotifier;
  private final WhenInvoicePaidPublishRecordChangedNotifier
      whenInvoicePaidPublishRecordChangedNotifier;

  public PublishRecordChangedToAuditBcMessageController(
      DomainEventMapper domainEventMapper,
      WhenInvoiceCreatedPublishRecordChangedNotifier whenInvoiceCreatedPublishRecordChangedNotifier,
      WhenInvoicePaidPublishRecordChangedNotifier whenInvoicePaidPublishRecordChangedNotifier) {

    this.domainEventMapper = Objects.requireNonNull(domainEventMapper);
    this.whenInvoiceCreatedPublishRecordChangedNotifier =
        Objects.requireNonNull(whenInvoiceCreatedPublishRecordChangedNotifier);
    this.whenInvoicePaidPublishRecordChangedNotifier =
        Objects.requireNonNull(whenInvoicePaidPublishRecordChangedNotifier);
  }

  @Override
  public void execute(DomainEventData message) {
    try {
      var input = DomainEventDataInput.create().setEvent(message);
      if (domainEventMapper
          .typeOf(InvoiceEvents.InvoiceCreated.class)
          .equals(message.eventType())) {
        whenInvoiceCreatedPublishRecordChangedNotifier.execute(input);
        return;
      }

      if (domainEventMapper.typeOf(InvoiceEvents.InvoicePaid.class).equals(message.eventType())) {
        whenInvoicePaidPublishRecordChangedNotifier.execute(input);
      }
    } catch (Exception e) {
      throw new MessageControllerException(e);
    }
  }
}
