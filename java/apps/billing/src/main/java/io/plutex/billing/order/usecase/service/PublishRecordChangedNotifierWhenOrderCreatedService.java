package io.plutex.billing.order.usecase.service;

import io.plutex.billing.order.entity.OrderEvents;
import io.plutex.billing.order.entity.OrderSnapshot;
import io.plutex.billing.order.usecase.port.in.WhenOrderCreatedPublishRecordChangedNotifier;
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

public class PublishRecordChangedNotifierWhenOrderCreatedService
    implements WhenOrderCreatedPublishRecordChangedNotifier {
  private final DomainEventMapper domainEventMapper;
  private final ExternalDomainEventPublisher<ExternalDomainEvent> externalDomainEventPublisher;

  public PublishRecordChangedNotifierWhenOrderCreatedService(
      DomainEventMapper domainEventMapper,
      ExternalDomainEventPublisher<ExternalDomainEvent> externalDomainEventPublisher) {
    this.domainEventMapper = Objects.requireNonNull(domainEventMapper);
    this.externalDomainEventPublisher = Objects.requireNonNull(externalDomainEventPublisher);
  }

  @Override
  public WhenOrderCreatedPublishRecordChangedNotifierOutput execute(DomainEventDataInput input) {
    Contract.requireNotNull("input", input);
    Contract.requireNotNull("event", input.getEvent());

    var output = WhenOrderCreatedPublishRecordChangedNotifierOutput.create();
    try {
      InternalDomainEvent event = domainEventMapper.toDomain(input.getEvent());
      if (!(event instanceof OrderEvents.OrderCreated orderCreated)) {
        return output.ignore();
      }

      String snapshot =
          Objects.requireNonNull(orderCreated.metadata().get(OrderSnapshot.SNAPSHOT), "snapshot");

      externalDomainEventPublisher.publish(
          new RecordChanged(
              orderCreated.id(),
              "orders",
              orderCreated.orderId().value(),
              Action.INSERT,
              null,
              snapshot,
              "system",
              orderCreated.occurredOn()));
      return output.succeed();
    } catch (Exception e) {
      throw new UseCaseFailureException(e);
    }
  }
}
