package io.plutex.billing.order.usecase.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.plutex.billing.order.entity.OrderEvents;
import io.plutex.billing.order.entity.OrderEvents.OrderPaid;
import io.plutex.billing.order.entity.OrderId;
import io.plutex.billing.order.entity.OrderSnapshot;
import io.plutex.billing.order.usecase.port.in.WhenOrderPaidPublishRecordChangedNotifier;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

@BillingUseCaseTest
@WithOrder
class PublishRecordChangedNotifierWhenOrderPaidServiceTest {
  private static final Instant CREATED_AT = Instant.parse("2026-01-15T08:00:00.123Z");
  private static final OrderId ORDER_ID = OrderId.valueOf("order-1");
  private static final String PENDING = "{\"status\":\"PENDING\"}";
  private static final String PAID = "{\"status\":\"PAID\"}";

  @Autowired
  private WhenOrderPaidPublishRecordChangedNotifier notifier;

  @Autowired
  private DomainEventMapper mapper;

  @Autowired
  private ExternalDomainEventMapper externalMapper;

  @Autowired
  private TestMessageBroker broker;

  @Autowired
  private TestEventCollector collector;

  @Test
  void execute_publishesAnUpdateWithBothSnapshots() {
    // Given OrderPaid carries the order snapshots before and after payment
    var event =
        orderPaid(Map.of(OrderSnapshot.PREVIOUS_SNAPSHOT, PENDING, OrderSnapshot.SNAPSHOT, PAID));

    // When the notifier processes the payment
    var output = notifier.execute(inputFor(event));

    // Then it publishes one UPDATE for orders showing the change from PENDING to PAID
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    broker.drain();
    assertThat(collector.events(Kind.EXTERNAL))
        .extracting(data -> externalMapper.toDomain(data, RecordChanged.class))
        .containsExactly(
            new RecordChanged(
                event.id(),
                "orders",
                "order-1",
                Action.UPDATE,
                PENDING,
                PAID,
                "system",
                event.occurredOn()));
  }

  @ParameterizedTest(name = "missing {0}")
  @ValueSource(strings = {OrderSnapshot.PREVIOUS_SNAPSHOT, OrderSnapshot.SNAPSHOT})
  void execute_failsWithoutPublishingWhenEitherSnapshotIsMissing(String missingKey) {
    // Given OrderPaid lacks either the previous or the current order snapshot
    var metadata =
        missingKey.equals(OrderSnapshot.PREVIOUS_SNAPSHOT)
            ? Map.of(OrderSnapshot.SNAPSHOT, PAID)
            : Map.of(OrderSnapshot.PREVIOUS_SNAPSHOT, PENDING);
    var input = inputFor(orderPaid(metadata));

    // When the notifier tries to report the payment
    assertThatThrownBy(() -> notifier.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(NullPointerException.class)
        .hasMessageContaining(missingKey);

    // Then it identifies the missing snapshot and publishes nothing
    assertThat(broker.size()).isZero();
  }

  private OrderPaid orderPaid(Map<String, String> metadata) {
    return new OrderPaid(ORDER_ID, UUID.randomUUID(), CREATED_AT.plusSeconds(60), metadata);
  }

  private DomainEventDataInput inputFor(OrderEvents event) {
    return DomainEventDataInput.create().setEvent(mapper.toData(event));
  }
}
