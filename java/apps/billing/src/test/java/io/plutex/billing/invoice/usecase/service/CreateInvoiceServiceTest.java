package io.plutex.billing.invoice.usecase.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.plutex.billing.invoice.entity.Invoice;
import io.plutex.billing.invoice.entity.InvoiceEvents.InvoiceCreated;
import io.plutex.billing.invoice.entity.InvoiceId;
import io.plutex.billing.invoice.entity.InvoiceSnapshot;
import io.plutex.billing.invoice.entity.InvoiceStatus;
import io.plutex.billing.invoice.usecase.port.in.CreateInvoiceUseCase;
import io.plutex.billing.invoice.usecase.port.in.CreateInvoiceUseCase.CreateInvoiceInput;
import io.plutex.billing.invoice.usecase.port.in.InvoiceUseCaseErrorCode;
import io.plutex.billing.order.entity.OrderEvents.OrderCreated;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput.OrderItemInput;
import io.plutex.billing.testing.BillingUseCaseTest;
import io.plutex.billing.testing.WithInvoice;
import io.plutex.billing.testing.WithOrder;
import io.plutex.core.common.json.Json;
import io.plutex.core.ddd.usecase.port.in.interactor.ExitCode;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import io.plutex.core.ddd.usecase.port.out.repository.RepositoryException;
import io.plutex.integration.message.testing.api.outbox.OutboxAssertions;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.jdbc.JdbcTestUtils;

@BillingUseCaseTest
@WithOrder
@WithInvoice
class CreateInvoiceServiceTest {
  @Autowired
  private CreateInvoiceUseCase createInvoice;

  @Autowired
  private CreateOrderUseCase createOrder;

  @Autowired
  private Repository<Invoice, InvoiceId> invoices;

  @Autowired
  private OutboxAssertions outbox;

  @Autowired
  private JdbcTemplate jdbc;

  @ParameterizedTest(name = "invoice total = {0}")
  @ValueSource(ints = {0, 99_999_999})
  void execute_issuesAnInvoiceAndBindsItsGeneratedIdToTheEventAndSnapshot(int total) {
    // Given an order total at either end of the valid invoice range
    String orderId = givenOrder(1, total);
    var input = new CreateInvoiceInput().setOrderId(orderId).setTotalAmount(total);

    // When an invoice is issued for the full amount
    var output = createInvoice.execute(input);

    // Then InvoiceCreated and its snapshot carry the issued invoice's ID and total
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    var invoiceId = InvoiceId.valueOf(Long.valueOf(output.getId()));
    assertThat(invoiceId.value()).isPositive();
    var invoice = invoices.findById(invoiceId).orElseThrow();
    assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ISSUED);
    assertThat(invoice.getOrderId().value()).isEqualTo(orderId);
    assertThat(invoice.getInvoiceNumber().value()).startsWith("INV-");
    assertThat(invoice.getTotalAmount().value()).isEqualTo(BigDecimal.valueOf(total).setScale(2));

    var event = outbox.assertPending(InvoiceCreated.class, output.getId());
    assertThat(event.invoiceId()).isEqualTo(invoiceId);
    assertThat(event.orderId()).isEqualTo(invoice.getOrderId());
    assertThat(event.invoiceNumber()).isEqualTo(invoice.getInvoiceNumber());
    assertThat(event.totalAmount()).isEqualTo(invoice.getTotalAmount());
    assertThat(event.status()).isEqualTo(InvoiceStatus.ISSUED);
    assertThat(event.issuedAt().toEpochMilli()).isEqualTo(invoice.getIssuedAt().toEpochMilli());
    assertThat(event.occurredOn()).isEqualTo(event.issuedAt());
    var snapshot =
        Json.readValue(event.metadata().get(InvoiceSnapshot.SNAPSHOT), InvoiceSnapshot.class);
    assertThat(snapshot.id()).isEqualTo(invoiceId.value());
    assertThat(snapshot.orderId()).isEqualTo(orderId);
    assertThat(snapshot.invoiceNumber()).isEqualTo(invoice.getInvoiceNumber().value());
    assertThat(snapshot.status()).isEqualTo("ISSUED");
    assertThat(snapshot.totalAmount()).isEqualByComparingTo(invoice.getTotalAmount().value());
    assertThat(snapshot.issuedAt()).isEqualTo(invoice.getIssuedAt().toEpochMilli());
  }

  @Test
  void execute_reportsAnUnknownOrderWithoutIssuingAnInvoice() {
    // Given an invoice request refers to an unknown order
    var input = new CreateInvoiceInput().setOrderId("missing").setTotalAmount(150);

    // When the service tries to issue the invoice
    var output = createInvoice.execute(input);

    // Then it reports ORDER_NOT_FOUND without storing an invoice or event
    assertThat(output.getExitCode()).isEqualTo(ExitCode.FAILURE);
    assertThat(output.getErrorCode()).isEqualTo(InvoiceUseCaseErrorCode.ORDER_NOT_FOUND);
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "invoices")).isZero();
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isZero();
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, 100_000_000})
  void execute_rejectsTotalsOutsideTheInvoiceAmountRange(int total) {
    // Given an existing order and an invoice amount just outside the valid range
    String orderId = givenOrder(2, 75);
    var input = new CreateInvoiceInput().setOrderId(orderId).setTotalAmount(total);

    // When the service tries to issue the invoice for that amount
    assertThatThrownBy(() -> createInvoice.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(IllegalArgumentException.class);

    // Then no invoice is issued and only the original order event remains in the outbox
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "invoices")).isZero();
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isOne();
    outbox.assertPending(OrderCreated.class, orderId);
  }

  @Test
  void execute_preservesTheFirstInvoiceAndItsEventWhenTheOrderIsInvoicedAgain() {
    // Given the order already has an invoice for 150
    String orderId = givenOrder(2, 75);
    var first = givenInvoice(orderId, 150);
    var created = outbox.assertPending(InvoiceCreated.class, first.toString());
    var duplicate = new CreateInvoiceInput().setOrderId(orderId).setTotalAmount(300);

    // When a second invoice for 300 is requested for the same order
    assertThatThrownBy(() -> createInvoice.execute(duplicate))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(RepositoryException.class);

    // Then the original invoice and its creation event remain unchanged
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "invoices")).isOne();
    var invoice = invoices.findById(first).orElseThrow();
    assertThat(invoice.getTotalAmount().value()).isEqualTo(new BigDecimal("150.00"));
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isEqualTo(2);
    assertThat(outbox.assertPending(InvoiceCreated.class, first.toString())).isEqualTo(created);
  }

  private String givenOrder(int quantity, long unitPrice) {
    var item =
        new OrderItemInput().setProductName("Tea").setQuantity(quantity).setUnitPrice(unitPrice);
    var input = new CreateOrderInput().setCustomerName("Alice").setItems(List.of(item));
    var output = createOrder.execute(input);
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    return output.getId();
  }

  private InvoiceId givenInvoice(String orderId, int total) {
    var input = new CreateInvoiceInput().setOrderId(orderId).setTotalAmount(total);
    var output = createInvoice.execute(input);
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    return InvoiceId.valueOf(Long.valueOf(output.getId()));
  }
}
