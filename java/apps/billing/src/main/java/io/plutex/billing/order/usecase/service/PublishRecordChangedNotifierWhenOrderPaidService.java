package io.plutex.billing.order.usecase.service;

import io.plutex.billing.order.entity.OrderEvents;
import io.plutex.billing.order.entity.OrderSnapshot;
import io.plutex.billing.order.usecase.port.in.WhenOrderPaidPublishRecordChangedNotifier;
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

public class PublishRecordChangedNotifierWhenOrderPaidService
    implements WhenOrderPaidPublishRecordChangedNotifier {
  private final DomainEventMapper domainEventMapper;
  private final ExternalDomainEventPublisher<ExternalDomainEvent> externalDomainEventPublisher;

  public PublishRecordChangedNotifierWhenOrderPaidService(
      DomainEventMapper domainEventMapper,
      ExternalDomainEventPublisher<ExternalDomainEvent> externalDomainEventPublisher) {
    this.domainEventMapper = Objects.requireNonNull(domainEventMapper);
    this.externalDomainEventPublisher = Objects.requireNonNull(externalDomainEventPublisher);
  }

  @Override
  public WhenOrderPaidPublishRecordChangedNotifierOutput execute(DomainEventDataInput input) {
    Contract.requireNotNull("input", input);
    Contract.requireNotNull("event", input.getEvent());

    var output = WhenOrderPaidPublishRecordChangedNotifierOutput.create();
    try {
      InternalDomainEvent event = domainEventMapper.toDomain(input.getEvent());
      if (!(event instanceof OrderEvents.OrderPaid orderPaid)) {
        return output.ignore();
      }

      var metadata = orderPaid.metadata();
      String previousSnapshot =
          Objects.requireNonNull(metadata.get(OrderSnapshot.PREVIOUS_SNAPSHOT), "previousSnapshot");
      String snapshot = Objects.requireNonNull(metadata.get(OrderSnapshot.SNAPSHOT), "snapshot");

      externalDomainEventPublisher.publish(
          new RecordChanged(
              orderPaid.id(),
              "orders",
              orderPaid.orderId().value(),
              Action.UPDATE,
              previousSnapshot,
              snapshot,
              "system",
              orderPaid.occurredOn()));
      return output.succeed();
    } catch (Exception e) {
      throw new UseCaseFailureException(e);
    }
  }
}
