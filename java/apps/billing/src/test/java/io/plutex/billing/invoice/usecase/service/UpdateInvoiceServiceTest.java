package io.plutex.billing.invoice.usecase.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.plutex.billing.invoice.entity.Invoice;
import io.plutex.billing.invoice.entity.InvoiceEvents.InvoicePaid;
import io.plutex.billing.invoice.entity.InvoiceId;
import io.plutex.billing.invoice.entity.InvoiceSnapshot;
import io.plutex.billing.invoice.entity.InvoiceStatus;
import io.plutex.billing.invoice.usecase.port.InvoiceStatusCode;
import io.plutex.billing.invoice.usecase.port.in.CreateInvoiceUseCase;
import io.plutex.billing.invoice.usecase.port.in.CreateInvoiceUseCase.CreateInvoiceInput;
import io.plutex.billing.invoice.usecase.port.in.InvoiceUseCaseErrorCode;
import io.plutex.billing.invoice.usecase.port.in.UpdateInvoiceUseCase;
import io.plutex.billing.invoice.usecase.port.in.UpdateInvoiceUseCase.UpdateInvoiceInput;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput.OrderItemInput;
import io.plutex.billing.testing.BillingUseCaseTest;
import io.plutex.billing.testing.WithInvoice;
import io.plutex.billing.testing.WithOrder;
import io.plutex.core.common.json.Json;
import io.plutex.core.ddd.usecase.port.in.interactor.ExitCode;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import io.plutex.integration.message.testing.api.outbox.OutboxAssertions;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.jdbc.JdbcTestUtils;

@BillingUseCaseTest
@WithOrder
@WithInvoice
class UpdateInvoiceServiceTest {
  @Autowired
  private UpdateInvoiceUseCase updateInvoice;

  @Autowired
  private CreateOrderUseCase createOrder;

  @Autowired
  private CreateInvoiceUseCase createInvoice;

  @Autowired
  private Repository<Invoice, InvoiceId> invoices;

  @Autowired
  private OutboxAssertions outbox;

  @Autowired
  private JdbcTemplate jdbc;

  @Test
  void execute_paysOnlyTheMatchingInvoiceAndRecordsBothSnapshots() {
    // Given two orders have separate invoices for the same amount
    String orderId = givenOrder();
    var invoiceId = givenInvoice(orderId, 150);
    var otherId = givenInvoice(givenOrder(), 150);
    var before = invoices.findById(invoiceId).orElseThrow();

    // When payment is recorded for the first order
    var output = updateInvoice.execute(payment(orderId));

    // Then only its invoice is paid and InvoicePaid includes both snapshots
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(output.getId()).isEqualTo(invoiceId.toString());
    var after = invoices.findById(invoiceId).orElseThrow();
    assertThat(after.getStatus()).isEqualTo(InvoiceStatus.PAID);
    assertThat(after.getTotalAmount()).isEqualTo(before.getTotalAmount());
    assertThat(after.getIssuedAt()).isEqualTo(before.getIssuedAt());
    assertThat(invoices.findById(otherId).orElseThrow().getStatus())
        .isEqualTo(InvoiceStatus.ISSUED);

    var paid = outbox.assertPending(InvoicePaid.class, output.getId());
    assertThat(paid.invoiceId()).isEqualTo(invoiceId);
    assertThat(paid.orderId().value()).isEqualTo(orderId);
    assertThat(paid.invoiceNumber()).isEqualTo(before.getInvoiceNumber());
    assertThat(paid.status()).isEqualTo(InvoiceStatus.PAID);
    assertThat(paid.totalAmount()).isEqualTo(before.getTotalAmount());
    assertThat(paid.issuedAt()).isEqualTo(before.getIssuedAt());
    assertThat(
            Json.readValue(
                paid.metadata().get(InvoiceSnapshot.PREVIOUS_SNAPSHOT), InvoiceSnapshot.class))
        .isEqualTo(InvoiceSnapshot.from(before));
    assertThat(Json.readValue(paid.metadata().get(InvoiceSnapshot.SNAPSHOT), InvoiceSnapshot.class))
        .isEqualTo(InvoiceSnapshot.from(after));
  }

  @Test
  void execute_ignoresRepeatedPaymentAndKeepsTheOriginalEvent() {
    // Given an invoice has been paid and its payment event is still in the outbox
    String orderId = givenOrder();
    var invoiceId = givenInvoice(orderId, 150);
    assertThat(updateInvoice.execute(payment(orderId)).getExitCode()).isEqualTo(ExitCode.SUCCESS);
    var first = outbox.assertPending(InvoicePaid.class, invoiceId.toString());

    // When the same payment is submitted again
    var output = updateInvoice.execute(payment(orderId));

    // Then the duplicate is ignored and the original payment event remains unchanged
    assertThat(output.getExitCode()).isEqualTo(ExitCode.IGNORED);
    assertThat(invoices.findById(invoiceId).orElseThrow().isPaid()).isTrue();
    assertThat(outbox.assertPending(InvoicePaid.class, invoiceId.toString())).isEqualTo(first);
  }

  @Test
  void execute_ignoresAnUnchangedIssuedStatusWithoutRecordingPayment() {
    // Given an invoice with status ISSUED
    String orderId = givenOrder();
    var invoiceId = givenInvoice(orderId, 150);
    var input = new UpdateInvoiceInput().setOrderId(orderId).setStatus(InvoiceStatusCode.ISSUED);

    // When an update requests the same status
    var output = updateInvoice.execute(input);

    // Then the update is ignored and no payment event is recorded
    assertThat(output.getExitCode()).isEqualTo(ExitCode.IGNORED);
    assertThat(invoices.findById(invoiceId).orElseThrow().getStatus())
        .isEqualTo(InvoiceStatus.ISSUED);
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isEqualTo(2);
  }

  @Test
  void execute_reportsAnOrderWithoutAnInvoice() {
    // Given an order has no invoice yet
    String orderId = givenOrder();

    // When payment is requested for that order's invoice
    var output = updateInvoice.execute(payment(orderId));

    // Then the service reports INVOICE_NOT_FOUND and adds no event to the outbox
    assertThat(output.getExitCode()).isEqualTo(ExitCode.FAILURE);
    assertThat(output.getErrorCode()).isEqualTo(InvoiceUseCaseErrorCode.INVOICE_NOT_FOUND);
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isOne();
  }

  @Test
  void execute_reportsAnInvoiceThatDisappearedAfterTheIdLookup() {
    // Given the order lookup returns an invoice ID that no longer exists
    // Simulate an inquiry that completed just before the invoice was removed.
    UpdateInvoiceUseCase withStaleId =
        new UpdateInvoiceService(invoices, input -> Optional.of(42L));

    // When the service tries to record a payment against that ID
    var output = withStaleId.execute(payment("order-1"));

    // Then it reports INVOICE_NOT_FOUND and the outbox stays empty
    assertThat(output.getExitCode()).isEqualTo(ExitCode.FAILURE);
    assertThat(output.getErrorCode()).isEqualTo(InvoiceUseCaseErrorCode.INVOICE_NOT_FOUND);
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isZero();
  }

  private String givenOrder() {
    var item = new OrderItemInput().setProductName("Tea").setQuantity(2).setUnitPrice(75L);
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

  private UpdateInvoiceInput payment(String orderId) {
    return new UpdateInvoiceInput().setOrderId(orderId).setStatus(InvoiceStatusCode.PAID);
  }
}
