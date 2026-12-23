package io.plutex.billing.invoice.usecase.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.plutex.billing.invoice.entity.Invoice;
import io.plutex.billing.invoice.entity.InvoiceEvents.InvoiceCreated;
import io.plutex.billing.invoice.entity.InvoiceId;
import io.plutex.billing.invoice.entity.InvoiceStatus;
import io.plutex.billing.invoice.usecase.port.in.WhenOrderCreatedCreateInvoiceReactor;
import io.plutex.billing.invoice.usecase.port.out.inquiry.GetInvoiceIdByOrderIdInquiry;
import io.plutex.billing.invoice.usecase.port.out.inquiry.GetInvoiceIdByOrderIdInquiry.GetInvoiceIdByOrderIdInquiryInput;
import io.plutex.billing.order.entity.OrderEvents.OrderCreated;
import io.plutex.billing.order.entity.OrderId;
import io.plutex.billing.order.entity.TotalAmount;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput.OrderItemInput;
import io.plutex.billing.testing.BillingUseCaseTest;
import io.plutex.billing.testing.WithInvoice;
import io.plutex.billing.testing.WithOrder;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.in.interactor.ExitCode;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventDataBuilder;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import io.plutex.integration.message.testing.api.outbox.OutboxAssertions;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.jdbc.JdbcTestUtils;

@BillingUseCaseTest
@WithOrder
@WithInvoice
class CreateInvoiceWhenOrderCreatedServiceTest {
  private static final Instant CREATED_AT = Instant.parse("2026-01-15T08:00:00.123Z");

  @Autowired
  private WhenOrderCreatedCreateInvoiceReactor createInvoiceWhenOrderCreated;

  @Autowired
  private CreateOrderUseCase createOrder;

  @Autowired
  private DomainEventMapper mapper;

  @Autowired
  private GetInvoiceIdByOrderIdInquiry invoiceIdByOrder;

  @Autowired
  private Repository<Invoice, InvoiceId> invoices;

  @Autowired
  private OutboxAssertions outbox;

  @Autowired
  private JdbcTemplate jdbc;

  @Test
  void execute_issuesAnInvoiceForTheOrderTotal() {
    // Given an order for two teas at 75 each
    String orderId = givenOrder("Tea", 2, 75);
    var created = outbox.assertPending(OrderCreated.class, orderId);
    var input = DomainEventDataInput.create().setEvent(mapper.toData(created));

    // When the invoice service receives OrderCreated
    var output = createInvoiceWhenOrderCreated.execute(input);

    // Then it issues an invoice for 150 and records the same total in InvoiceCreated
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    var id =
        invoiceIdByOrder
            .query(new GetInvoiceIdByOrderIdInquiryInput().setOrderId(orderId))
            .orElseThrow();
    var invoice = invoices.findById(InvoiceId.valueOf(id)).orElseThrow();
    assertThat(invoice.getOrderId()).isEqualTo(created.orderId());
    assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ISSUED);
    assertThat(invoice.getTotalAmount().value()).isEqualTo(new BigDecimal("150.00"));
    var issued = outbox.assertPending(InvoiceCreated.class, id.toString());
    assertThat(issued.orderId()).isEqualTo(created.orderId());
    assertThat(issued.totalAmount()).isEqualTo(invoice.getTotalAmount());
  }

  @Test
  void execute_preservesTheCauseWhenTheOrderTotalExceedsTheInvoiceLimit() {
    // Given an order whose total exceeds the invoice limit
    // Orders accept int totals. The first whole amount outside DECIMAL(10, 2) is 100,000,000.
    String orderId = givenOrder("Equipment", 1, 100_000_000);
    var created = outbox.assertPending(OrderCreated.class, orderId);
    var input = DomainEventDataInput.create().setEvent(mapper.toData(created));

    // When the invoice service processes OrderCreated
    assertThatThrownBy(() -> createInvoiceWhenOrderCreated.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(IllegalArgumentException.class);

    // Then the failure retains the amount error and only OrderCreated remains in the outbox
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "invoices")).isZero();
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isOne();
    assertThat(outbox.assertPending(OrderCreated.class, orderId)).isEqualTo(created);
  }

  @Test
  void execute_raisesTheCommandFailureWhenTheOrderDoesNotExist() {
    // Given an OrderCreated event refers to an order that does not exist
    var created =
        new OrderCreated(
            OrderId.valueOf("missing"),
            TotalAmount.valueOf(150),
            UUID.randomUUID(),
            CREATED_AT,
            Map.of());
    var input = DomainEventDataInput.create().setEvent(mapper.toData(created));

    // When the invoice service tries to issue the invoice
    assertThatThrownBy(() -> createInvoiceWhenOrderCreated.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasMessageContaining("missing");

    // Then the failure identifies the missing order and no invoice or event is stored
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "invoices")).isZero();
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isZero();
  }

  @Test
  void execute_preservesTheCauseWhenAnOrderCreatedPayloadCannotBeRead() {
    // Given an OrderCreated payload with an invalid event ID
    var invalid =
        DomainEventDataBuilder.json(mapper.typeOf(OrderCreated.class), Map.of("id", "invalid-uuid"))
            .build();
    var input = DomainEventDataInput.create().setEvent(invalid);

    // When the invoice service tries to read the event
    assertThatThrownBy(() -> createInvoiceWhenOrderCreated.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(IllegalArgumentException.class);

    // Then the failure preserves the parsing error and no invoice or event is stored
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "invoices")).isZero();
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isZero();
  }

  private String givenOrder(String productName, int quantity, long unitPrice) {
    var item =
        new OrderItemInput()
            .setProductName(productName)
            .setQuantity(quantity)
            .setUnitPrice(unitPrice);
    var input = new CreateOrderInput().setCustomerName("Alice").setItems(List.of(item));
    var output = createOrder.execute(input);
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    return output.getId();
  }
}
