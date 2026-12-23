package io.plutex.billing.invoice.usecase.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.plutex.billing.invoice.entity.InvoiceEvents;
import io.plutex.billing.invoice.entity.InvoiceEvents.InvoicePaid;
import io.plutex.billing.invoice.entity.InvoiceId;
import io.plutex.billing.invoice.entity.InvoiceNumber;
import io.plutex.billing.invoice.entity.InvoiceSnapshot;
import io.plutex.billing.invoice.entity.InvoiceStatus;
import io.plutex.billing.invoice.entity.InvoiceTotalAmount;
import io.plutex.billing.invoice.usecase.port.in.WhenInvoicePaidPublishRecordChangedNotifier;
import io.plutex.billing.order.entity.OrderId;
import io.plutex.billing.testing.BillingUseCaseTest;
import io.plutex.billing.testing.WithInvoice;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

@BillingUseCaseTest
@WithOrder
@WithInvoice
class PublishRecordChangedNotifierWhenInvoicePaidServiceTest {
  private static final Instant CREATED_AT = Instant.parse("2026-01-15T08:00:00.123Z");
  private static final OrderId ORDER_ID = OrderId.valueOf("order-1");
  private static final InvoiceId INVOICE_ID = InvoiceId.valueOf(42L);
  private static final InvoiceNumber NUMBER = InvoiceNumber.valueOf("INV-42");
  private static final InvoiceTotalAmount TOTAL =
      InvoiceTotalAmount.valueOf(new BigDecimal("150.00"));
  private static final String ISSUED = "{\"status\":\"ISSUED\"}";
  private static final String PAID = "{\"status\":\"PAID\"}";

  @Autowired
  private WhenInvoicePaidPublishRecordChangedNotifier notifier;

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
    // Given InvoicePaid carries the invoice snapshots before and after payment
    var event =
        invoicePaid(
            Map.of(InvoiceSnapshot.PREVIOUS_SNAPSHOT, ISSUED, InvoiceSnapshot.SNAPSHOT, PAID));

    // When the notifier processes the payment
    var output = notifier.execute(inputFor(event));

    // Then it publishes one UPDATE for invoices showing the change from ISSUED to PAID
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    broker.drain();
    assertThat(collector.events(Kind.EXTERNAL))
        .extracting(data -> externalMapper.toDomain(data, RecordChanged.class))
        .containsExactly(
            new RecordChanged(
                event.id(),
                "invoices",
                "42",
                Action.UPDATE,
                ISSUED,
                PAID,
                "system",
                event.occurredOn()));
  }

  @ParameterizedTest(name = "missing {0}")
  @ValueSource(strings = {InvoiceSnapshot.PREVIOUS_SNAPSHOT, InvoiceSnapshot.SNAPSHOT})
  void execute_failsWithoutPublishingWhenEitherSnapshotIsMissing(String missingKey) {
    // Given InvoicePaid lacks either the previous or the current invoice snapshot
    var metadata =
        missingKey.equals(InvoiceSnapshot.PREVIOUS_SNAPSHOT)
            ? Map.of(InvoiceSnapshot.SNAPSHOT, PAID)
            : Map.of(InvoiceSnapshot.PREVIOUS_SNAPSHOT, ISSUED);
    var input = inputFor(invoicePaid(metadata));

    // When the notifier tries to report the payment
    assertThatThrownBy(() -> notifier.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(NullPointerException.class)
        .hasMessageContaining(missingKey);

    // Then it identifies the missing snapshot and publishes nothing
    assertThat(broker.size()).isZero();
  }

  private InvoicePaid invoicePaid(Map<String, String> metadata) {
    return new InvoicePaid(
        INVOICE_ID,
        ORDER_ID,
        NUMBER,
        InvoiceStatus.PAID,
        TOTAL,
        CREATED_AT,
        UUID.randomUUID(),
        CREATED_AT.plusSeconds(60),
        metadata);
  }

  private DomainEventDataInput inputFor(InvoiceEvents event) {
    return DomainEventDataInput.create().setEvent(mapper.toData(event));
  }
}
