package io.plutex.billing.order.usecase.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.plutex.billing.order.entity.OrderEvents;
import io.plutex.billing.order.entity.OrderEvents.OrderCreated;
import io.plutex.billing.order.entity.OrderId;
import io.plutex.billing.order.entity.OrderSnapshot;
import io.plutex.billing.order.entity.TotalAmount;
import io.plutex.billing.order.usecase.port.in.WhenOrderCreatedPublishRecordChangedNotifier;
import io.plutex.billing.testing.BillingUseCaseTest;
import io.plutex.billing.testing.WithOrder;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.in.interactor.ExitCode;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventMapper;
import io.plutex.core.message.subscription.EventSubscription.Kind;
import io.plutex.integration.common.api.externalevent.domain.audit.ExternalAuditLogEvents.Action;
import io.plutex.integration.common.api.externalevent.domain.audit.ExternalAuditLogEvents.RecordChanged;
import io.plutex.integration.message.testing.api.broker.TestEventCollector;
import io.plutex.integration.message.testing.api.broker.TestMessageBroker;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@BillingUseCaseTest
@WithOrder
class PublishRecordChangedNotifierWhenOrderCreatedServiceTest {
  private static final Instant CREATED_AT = Instant.parse("2026-01-15T08:00:00.123Z");
  private static final OrderId ORDER_ID = OrderId.valueOf("order-1");
  private static final String PENDING = "{\"status\":\"PENDING\"}";

  @Autowired
  private WhenOrderCreatedPublishRecordChangedNotifier notifier;

  @Autowired
  private DomainEventMapper mapper;

  @Autowired
  private ExternalDomainEventMapper externalMapper;

  @Autowired
  private TestMessageBroker broker;

  @Autowired
  private TestEventCollector collector;

  @Test
  void execute_publishesAnInsertWithOnlyTheInitialSnapshot() {
    // Given OrderCreated carries the initial PENDING snapshot
    var event = orderCreated(Map.of(OrderSnapshot.SNAPSHOT, PENDING));

    // When the notifier processes the new order
    var output = notifier.execute(inputFor(event));

    // Then it publishes one INSERT for orders with only the initial snapshot
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    broker.drain();
    assertThat(collector.events(Kind.EXTERNAL))
        .extracting(data -> externalMapper.toDomain(data, RecordChanged.class))
        .containsExactly(
            new RecordChanged(
                event.id(),
                "orders",
                "order-1",
                Action.INSERT,
                null,
                PENDING,
                "system",
                event.occurredOn()));
  }

  @Test
  void execute_failsWithoutPublishingWhenTheInitialSnapshotIsMissing() {
    // Given OrderCreated lacks the initial order snapshot
    var input = inputFor(orderCreated(Map.of()));

    // When the notifier tries to report the new order
    assertThatThrownBy(() -> notifier.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(NullPointerException.class)
        .hasMessageContaining(OrderSnapshot.SNAPSHOT);

    // Then it identifies the missing snapshot and publishes nothing
    assertThat(broker.size()).isZero();
  }

  private OrderCreated orderCreated(Map<String, String> metadata) {
    return new OrderCreated(
        ORDER_ID, TotalAmount.valueOf(150), UUID.randomUUID(), CREATED_AT, metadata);
  }

  private DomainEventDataInput inputFor(OrderEvents event) {
    return DomainEventDataInput.create().setEvent(mapper.toData(event));
  }
}
