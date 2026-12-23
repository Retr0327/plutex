package io.plutex.billing.invoice.usecase.service;

import static io.plutex.billing.common.adapter.in.messaging.BillingMessagingQueues.InternalDomainEvent.INVOICE_PUBLISH_RECORD_CHANGED;
import static io.plutex.billing.common.adapter.in.messaging.BillingMessagingQueues.InternalDomainEvent.INVOICE_SYNC_FROM_ORDER;
import static io.plutex.billing.common.adapter.in.messaging.BillingMessagingQueues.InternalDomainEvent.ORDER_PUBLISH_RECORD_CHANGED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.plutex.billing.invoice.entity.Invoice;
import io.plutex.billing.invoice.entity.InvoiceEvents.InvoiceCreated;
import io.plutex.billing.invoice.entity.InvoiceEvents.InvoicePaid;
import io.plutex.billing.invoice.entity.InvoiceId;
import io.plutex.billing.invoice.entity.InvoiceStatus;
import io.plutex.billing.invoice.usecase.port.out.inquiry.GetInvoiceIdByOrderIdInquiry;
import io.plutex.billing.invoice.usecase.port.out.inquiry.GetInvoiceIdByOrderIdInquiry.GetInvoiceIdByOrderIdInquiryInput;
import io.plutex.billing.order.entity.OrderEvents.OrderCreated;
import io.plutex.billing.order.entity.OrderEvents.OrderPaid;
import io.plutex.billing.order.usecase.port.OrderStatusCode;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput.OrderItemInput;
import io.plutex.billing.order.usecase.port.in.UpdateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.UpdateOrderUseCase.UpdateOrderInput;
import io.plutex.billing.testing.BillingUseCaseTest;
import io.plutex.billing.testing.WithInvoice;
import io.plutex.billing.testing.WithOrder;
import io.plutex.core.ddd.usecase.port.in.interactor.ExitCode;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.ddd.usecase.port.inout.messaging.DomainEventDataPublisher;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import io.plutex.core.message.subscription.EventSubscription.Kind;
import io.plutex.integration.message.api.outbox.RelayOutbox;
import io.plutex.integration.message.api.outbox.RelayOutbox.RelayOutboxInput;
import io.plutex.integration.message.testing.api.broker.TestEventCollector;
import io.plutex.integration.message.testing.api.broker.TestMessageBroker;
import io.plutex.integration.message.testing.api.inbox.InboxAssertions;
import io.plutex.integration.message.testing.api.outbox.OutboxAssertions;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.jdbc.JdbcTestUtils;

@BillingUseCaseTest
@WithOrder
@WithInvoice
class OrderInvoiceDeliveryServiceTest {
  @Autowired
  private CreateOrderUseCase createOrder;

  @Autowired
  private UpdateOrderUseCase updateOrder;

  @Autowired
  private GetInvoiceIdByOrderIdInquiry invoiceIdByOrder;

  @Autowired
  private Repository<Invoice, InvoiceId> invoices;

  @Autowired
  private RelayOutbox relay;

  @Autowired
  private OutboxAssertions outbox;

  @Autowired
  private InboxAssertions inbox;

  @Autowired
  private TestMessageBroker broker;

  @Autowired
  private TestEventCollector collector;

  @Autowired
  private DomainEventDataPublisher publisher;

  @Autowired
  private DomainEventMapper mapper;

  @Autowired
  private JdbcTemplate jdbc;

  @Test
  void delivery_issuesAndPaysOneInvoiceAndPublishesEachChangeOnceDespiteRedelivery() {
    // Given both events for the same order are waiting in the outbox
    String orderId = givenPaidOrder();
    var created = outbox.assertPending(OrderCreated.class, orderId);
    var paid = outbox.assertPending(OrderPaid.class, orderId);

    // When the order events reach both the invoice and audit consumers
    relayAndDeliver();

    // Then one invoice is paid and each change is published once even after redelivery
    for (var event : List.of(created, paid)) {
      outbox.assertPublished(event.id());
      inbox.assertProcessed(event.id(), INVOICE_SYNC_FROM_ORDER);
      inbox.assertProcessed(event.id(), ORDER_PUBLISH_RECORD_CHANGED);
    }
    var id =
        invoiceIdByOrder
            .query(new GetInvoiceIdByOrderIdInquiryInput().setOrderId(orderId))
            .orElseThrow();
    var invoice = invoices.findById(InvoiceId.valueOf(id)).orElseThrow();
    assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
    assertThat(invoice.getOrderId().value()).isEqualTo(orderId);
    var issued = outbox.assertPending(InvoiceCreated.class, id.toString());
    var settled = outbox.assertPending(InvoicePaid.class, id.toString());

    // The invoice commands wrote a new batch of events for the relay.
    relayAndDeliver();

    for (var event : List.of(issued, settled)) {
      outbox.assertPublished(event.id());
      inbox.assertProcessed(event.id(), INVOICE_PUBLISH_RECORD_CHANGED);
    }
    var changes = collector.events(Kind.EXTERNAL);
    assertThat(changes)
        .extracting(DomainEventData::id)
        .containsExactlyInAnyOrder(created.id(), paid.id(), issued.id(), settled.id());

    // Redeliver the same IDs to every matching consumer.
    var originals = collector.events(Kind.INTERNAL);
    assertThat(originals)
        .extracting(DomainEventData::id)
        .contains(created.id(), paid.id(), issued.id(), settled.id());
    originals.forEach(publisher::publishInternal);
    broker.drain();

    assertThat(invoices.findById(invoice.getId()).orElseThrow().getStatus())
        .isEqualTo(InvoiceStatus.PAID);
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "invoices")).isOne();
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isEqualTo(4);
    assertThat(collector.events(Kind.EXTERNAL)).isEqualTo(changes);
  }

  @Test
  void delivery_schedulesARetryWhenPaymentReachesTheInvoiceConsumerBeforeCreation() {
    // Given a paid order whose invoice has yet to be issued
    String orderId = givenPaidOrder();
    var paid = outbox.assertPending(OrderPaid.class, orderId);

    // When the invoice consumer receives OrderPaid before OrderCreated
    publisher.redeliverTo(INVOICE_SYNC_FROM_ORDER, mapper.toData(paid));

    assertThatThrownBy(broker::drain)
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining(INVOICE_SYNC_FROM_ORDER);

    // Then the inbox schedules a retry without issuing an invoice or publishing a change
    inbox.assertRetryWaiting(paid.id(), INVOICE_SYNC_FROM_ORDER, 1);
    inbox.assertNoEntry(paid.id(), ORDER_PUBLISH_RECORD_CHANGED);
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "invoices")).isZero();
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isEqualTo(2);
    assertThat(collector.events(Kind.EXTERNAL)).isEmpty();
  }

  private String givenPaidOrder() {
    var item = new OrderItemInput().setProductName("Tea").setQuantity(2).setUnitPrice(75L);
    var input = new CreateOrderInput().setCustomerName("Alice").setItems(List.of(item));
    var output = createOrder.execute(input);
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    String orderId = output.getId();

    var payment = new UpdateOrderInput().setOrderId(orderId).setStatus(OrderStatusCode.PAID);
    assertThat(updateOrder.execute(payment).getExitCode()).isEqualTo(ExitCode.SUCCESS);
    return orderId;
  }

  private void relayAndDeliver() {
    var result = relay.execute(new RelayOutboxInput().setBatchSize(10));
    assertThat(result.isSuccess()).isTrue();
    assertThat(result.getFailedCount()).isZero();
    broker.drain();
  }
}
