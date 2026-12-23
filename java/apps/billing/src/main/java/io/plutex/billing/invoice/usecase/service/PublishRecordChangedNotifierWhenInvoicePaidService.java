package io.plutex.billing.invoice.usecase.service;

import io.plutex.billing.invoice.entity.InvoiceEvents;
import io.plutex.billing.invoice.entity.InvoiceSnapshot;
import io.plutex.billing.invoice.usecase.port.in.WhenInvoicePaidPublishRecordChangedNotifier;
import io.plutex.core.dbc.Contract;
import io.plutex.core.ddd.model.InternalDomainEvent;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.messaging.ExternalDomainEventPublisher;
import io.plutex.integration.common.api.externalevent.domain.audit.ExternalAuditLogEvents.Action;
import io.plutex.integration.common.api.externalevent.domain.audit.ExternalAuditLogEvents.RecordChanged;
import java.util.Objects;

public class PublishRecordChangedNotifierWhenInvoicePaidService
    implements WhenInvoicePaidPublishRecordChangedNotifier {
  private final DomainEventMapper domainEventMapper;
  private final ExternalDomainEventPublisher<ExternalDomainEvent> externalDomainEventPublisher;

  public PublishRecordChangedNotifierWhenInvoicePaidService(
      DomainEventMapper domainEventMapper,
      ExternalDomainEventPublisher<ExternalDomainEvent> externalDomainEventPublisher) {
    this.domainEventMapper = Objects.requireNonNull(domainEventMapper);
    this.externalDomainEventPublisher = Objects.requireNonNull(externalDomainEventPublisher);
  }

  @Override
  public WhenInvoicePaidPublishRecordChangedNotifierOutput execute(DomainEventDataInput input) {
    Contract.requireNotNull("input", input);
    Contract.requireNotNull("event", input.getEvent());

    var output = WhenInvoicePaidPublishRecordChangedNotifierOutput.create();
    try {
      InternalDomainEvent event = domainEventMapper.toDomain(input.getEvent());
      if (!(event instanceof InvoiceEvents.InvoicePaid invoicePaid)) {
        return output.ignore();
      }

      var metadata = invoicePaid.metadata();
      String previousSnapshot =
          Objects.requireNonNull(
              metadata.get(InvoiceSnapshot.PREVIOUS_SNAPSHOT), "previousSnapshot");
      String snapshot = Objects.requireNonNull(metadata.get(InvoiceSnapshot.SNAPSHOT), "snapshot");

      externalDomainEventPublisher.publish(
          new RecordChanged(
              invoicePaid.id(),
              "invoices",
              invoicePaid.invoiceId().toString(),
              Action.UPDATE,
              previousSnapshot,
              snapshot,
              "system",
              invoicePaid.occurredOn()));
      return output.succeed();
    } catch (Exception e) {
      throw new UseCaseFailureException(e);
    }
  }
}
