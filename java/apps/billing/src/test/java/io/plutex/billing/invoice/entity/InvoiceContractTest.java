package io.plutex.billing.invoice.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.plutex.billing.invoice.entity.InvoiceEvents.InvoiceCreated;
import io.plutex.billing.invoice.entity.InvoiceEvents.InvoicePaid;
import io.plutex.billing.order.entity.OrderId;
import io.plutex.core.dbc.ClassInvariantViolationException;
import io.plutex.core.dbc.PreconditionViolationException;
import io.plutex.core.ddd.model.DateProvider;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Invoice Aggregate Contracts")
public class InvoiceContractTest {
  private static final Instant ISSUED_AT = Instant.parse("2026-01-15T08:00:00.123Z");
  private static final BigDecimal TOTAL = new BigDecimal("150.50");

  @BeforeEach
  void fixIssueTime() {
    DateProvider.useFixedInstant(ISSUED_AT);
  }

  @AfterEach
  void restoreClock() {
    DateProvider.useSystemTime();
  }

  private Invoice createIssuedInvoice() {
    Invoice invoice = Invoice.create(new Invoice.CreateArgs("order-1", "INV-001", TOTAL));
    invoice.clearDomainEvents();
    return invoice;
  }

  @Nested
  @DisplayName("create() Contracts")
  class CreateContracts {
    @Test
    @DisplayName("create() rejects null args")
    void create_rejects_null_args() {
      assertThatThrownBy(() -> Invoice.create(null))
          .isInstanceOf(PreconditionViolationException.class)
          .hasMessageContaining("args");
    }

    @Test
    @DisplayName("create() requires the order ID")
    void create_rejects_null_order_id() {
      assertThatThrownBy(() -> Invoice.create(new Invoice.CreateArgs(null, "INV-001", TOTAL)))
          .isInstanceOf(PreconditionViolationException.class)
          .hasMessageContaining("orderId");
    }

    @Test
    @DisplayName("create() requires the invoice number")
    void create_rejects_null_invoice_number() {
      assertThatThrownBy(() -> Invoice.create(new Invoice.CreateArgs("order-1", null, TOTAL)))
          .isInstanceOf(PreconditionViolationException.class)
          .hasMessageContaining("invoiceNumber");
    }

    @Test
    @DisplayName("create() requires the total amount")
    void create_rejects_null_total_amount() {
      assertThatThrownBy(() -> Invoice.create(new Invoice.CreateArgs("order-1", "INV-001", null)))
          .isInstanceOf(PreconditionViolationException.class)
          .hasMessageContaining("totalAmount");
    }

    @Test
    @DisplayName("create() rejects a blank invoice number")
    void create_rejects_blank_invoice_number() {
      assertThrows(
          IllegalArgumentException.class,
          () -> Invoice.create(new Invoice.CreateArgs("order-1", "  ", TOTAL)));
    }

    @Test
    @DisplayName("create() accepts 50 characters after trimming the invoice number")
    void create_ensures_the_longest_valid_invoice_number_is_preserved() {
      String number = "1".repeat(50);

      Invoice invoice =
          Invoice.create(new Invoice.CreateArgs("order-1", " " + number + " ", TOTAL));

      assertThat(invoice.getInvoiceNumber()).hasToString(number);
    }

    @Test
    @DisplayName("create() rejects invoice numbers longer than 50 characters")
    void create_rejects_an_overlong_invoice_number() {
      var args = new Invoice.CreateArgs("order-1", "1".repeat(51), TOTAL);

      assertThrows(IllegalArgumentException.class, () -> Invoice.create(args));
    }

    @Test
    @DisplayName("create() issues an unpaid invoice for the specified order and amount")
    void create_ensures_status_is_ISSUED() {
      var args = new Invoice.CreateArgs("order-1", "INV-001", new BigDecimal("150.5"));

      Invoice invoice = Invoice.create(args);

      assertThat(invoice.getId().isPersisted()).isFalse();
      assertThat(invoice.getOrderId()).isEqualTo(OrderId.valueOf("order-1"));
      assertThat(invoice.getInvoiceNumber().value()).isEqualTo("INV-001");
      assertThat(invoice.getTotalAmount().value()).isEqualTo(TOTAL);
      assertThat(invoice.getTotalAmount()).hasToString("150.50");
      assertThat(invoice.getIssuedAt()).isEqualTo(ISSUED_AT);
      assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ISSUED);
      assertThat(invoice.isPaid()).isFalse();
    }

    @Test
    @DisplayName("create() emits one InvoiceCreated with the initial snapshot")
    void create_emits_InvoiceCreated_event() {
      Invoice invoice = Invoice.create(new Invoice.CreateArgs("order-1", "INV-001", TOTAL));

      assertThat(invoice.getDomainEvents())
          .singleElement()
          .isInstanceOfSatisfying(
              InvoiceCreated.class,
              event -> {
                assertThat(event.invoiceId()).isEqualTo(invoice.getId());
                assertThat(event.source()).isEqualTo(invoice.getId().toString());
                assertThat(event.orderId()).isEqualTo(invoice.getOrderId());
                assertThat(event.invoiceNumber()).isEqualTo(invoice.getInvoiceNumber());
                assertThat(event.totalAmount().value()).isEqualTo(TOTAL);
                assertThat(event.status()).isEqualTo(InvoiceStatus.ISSUED);
                assertThat(event.issuedAt()).isEqualTo(ISSUED_AT);
                assertThat(event.occurredOn()).isEqualTo(ISSUED_AT);
                assertThat(event.metadata())
                    .containsEntry(InvoiceSnapshot.SNAPSHOT, InvoiceSnapshot.from(invoice).toJson())
                    .doesNotContainKey(InvoiceSnapshot.PREVIOUS_SNAPSHOT);
              });
    }
  }

  @Nested
  @DisplayName("reconstitute() Contracts")
  class ReconstituteContracts {
    @Test
    @DisplayName("reconstitute() rejects null args")
    void reconstitute_rejects_null_args() {
      assertThatThrownBy(() -> Invoice.reconstitute(null))
          .isInstanceOf(PreconditionViolationException.class)
          .hasMessageContaining("args");
    }

    @Test
    @DisplayName("reconstitute() restores the paid invoice without emitting events")
    void reconstitute_ensures_stored_state_without_events() {
      var args =
          new Invoice.ReconstituteArgs(
              42L,
              "order-1",
              "INV-001",
              InvoiceStatus.PAID.value(),
              TOTAL,
              ISSUED_AT.toEpochMilli());
      DateProvider.useFixedInstant(ISSUED_AT.plusSeconds(60));

      Invoice invoice = Invoice.reconstitute(args);

      assertThat(invoice.getId()).isEqualTo(InvoiceId.valueOf(42L));
      assertThat(invoice.getId().isPersisted()).isTrue();
      assertThat(invoice.getOrderId().value()).isEqualTo("order-1");
      assertThat(invoice.getInvoiceNumber().value()).isEqualTo("INV-001");
      assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
      assertThat(invoice.isPaid()).isTrue();
      assertThat(invoice.getTotalAmount().value()).isEqualTo(TOTAL);
      assertThat(invoice.getIssuedAt()).isEqualTo(ISSUED_AT);
      assertThat(invoice.getDomainEvents()).isEmpty();
    }
  }

  @Nested
  @DisplayName("paid() Contracts")
  class PaidContracts {
    @Test
    @DisplayName("paid() requires a valid invoice status before recording payment")
    void paid_rejects_missing_status() {
      Invoice invoice =
          new Invoice(
              InvoiceId.valueOf(42L),
              OrderId.valueOf("order-1"),
              InvoiceNumber.valueOf("INV-001"),
              null,
              InvoiceTotalAmount.valueOf(TOTAL),
              ISSUED_AT);

      assertThatThrownBy(invoice::paid)
          .isInstanceOf(ClassInvariantViolationException.class)
          .hasMessageContaining("Invoice status");
      assertThat(invoice.getDomainEvents()).isEmpty();
    }

    @Test
    @DisplayName("paid() marks the same invoice as paid and preserves its total and issue time")
    void paid_ensures_status_is_PAID() {
      Invoice invoice = createIssuedInvoice();
      DateProvider.useFixedInstant(ISSUED_AT.plusSeconds(60));

      Invoice result = invoice.paid();

      assertThat(result).isSameAs(invoice);
      assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
      assertThat(invoice.isPaid()).isTrue();
      assertThat(invoice.getTotalAmount().value()).isEqualTo(TOTAL);
      assertThat(invoice.getIssuedAt()).isEqualTo(ISSUED_AT);
    }

    @Test
    @DisplayName("paid() emits one InvoicePaid with the issued and paid snapshots")
    void paid_emits_InvoicePaid_event() {
      Invoice invoice = createIssuedInvoice();
      String before = InvoiceSnapshot.from(invoice).toJson();
      Instant paidAt = ISSUED_AT.plusSeconds(60);
      DateProvider.useFixedInstant(paidAt);

      invoice.paid();

      assertThat(invoice.getDomainEvents())
          .singleElement()
          .isInstanceOfSatisfying(
              InvoicePaid.class,
              event -> {
                assertThat(event.invoiceId()).isEqualTo(invoice.getId());
                assertThat(event.orderId()).isEqualTo(invoice.getOrderId());
                assertThat(event.invoiceNumber()).isEqualTo(invoice.getInvoiceNumber());
                assertThat(event.status()).isEqualTo(InvoiceStatus.PAID);
                assertThat(event.totalAmount().value()).isEqualTo(TOTAL);
                assertThat(event.issuedAt()).isEqualTo(ISSUED_AT);
                assertThat(event.occurredOn()).isEqualTo(paidAt);
                assertThat(event.metadata())
                    .containsEntry(InvoiceSnapshot.PREVIOUS_SNAPSHOT, before)
                    .containsEntry(
                        InvoiceSnapshot.SNAPSHOT, InvoiceSnapshot.from(invoice).toJson());
              });
    }

    @Test
    @DisplayName("paid() on a paid invoice records no second payment")
    void paid_is_idempotent() {
      Invoice invoice = createIssuedInvoice().paid();
      invoice.clearDomainEvents();
      DateProvider.useFixedInstant(ISSUED_AT.plusSeconds(90));

      Invoice result = invoice.paid();

      assertThat(result).isSameAs(invoice);
      assertThat(invoice.isPaid()).isTrue();
      assertThat(invoice.getDomainEvents()).isEmpty();
    }

    @Test
    @DisplayName("paid() appends InvoicePaid after a pending InvoiceCreated")
    void paid_preserves_the_creation_event_before_payment() {
      Invoice invoice = Invoice.create(new Invoice.CreateArgs("order-1", "INV-001", TOTAL));
      DateProvider.useFixedInstant(ISSUED_AT.plusSeconds(60));

      invoice.paid();

      var mapper = InvoiceEvents.mapper();
      assertThat(invoice.getDomainEvents())
          .extracting(event -> mapper.toMappingType(event))
          .containsExactly(
              InvoiceEvents.MAPPING_TYPE_PREFIX + "InvoiceCreated",
              InvoiceEvents.MAPPING_TYPE_PREFIX + "InvoicePaid");
    }
  }

  @Nested
  @DisplayName("reviseTotalAmount() Contracts")
  class ReviseTotalAmountContracts {
    @Test
    @DisplayName("reviseTotalAmount() requires an existing total before replacing it")
    void reviseTotalAmount_rejects_missing_original_total() {
      Invoice invoice =
          new Invoice(
              InvoiceId.valueOf(42L),
              OrderId.valueOf("order-1"),
              InvoiceNumber.valueOf("INV-001"),
              InvoiceStatus.ISSUED,
              null,
              ISSUED_AT);

      assertThatThrownBy(() -> invoice.reviseTotalAmount(TOTAL))
          .isInstanceOf(ClassInvariantViolationException.class)
          .hasMessageContaining("Total amount");
      assertThat(invoice.getTotalAmount()).isNull();
    }

    @Test
    @DisplayName("reviseTotalAmount() rejects a null amount")
    void reviseTotalAmount_rejects_null_amount() {
      Invoice invoice = createIssuedInvoice();

      assertThatThrownBy(() -> invoice.reviseTotalAmount(null))
          .isInstanceOf(PreconditionViolationException.class)
          .hasMessageContaining("amount");
    }

    @ParameterizedTest(name = "invalid amount = {0}")
    @ValueSource(strings = {"-0.01", "1.001", "100000000.00"})
    @DisplayName("reviseTotalAmount() rejects invalid amounts without changing the invoice")
    void reviseTotalAmount_rejects_invalid_amount(String amount) {
      Invoice invoice = createIssuedInvoice();

      assertThrows(
          IllegalArgumentException.class, () -> invoice.reviseTotalAmount(new BigDecimal(amount)));

      assertThat(invoice.getTotalAmount().value()).isEqualTo(TOTAL);
      assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ISSUED);
      assertThat(invoice.getDomainEvents()).isEmpty();
    }

    @ParameterizedTest(name = "new amount = {0}")
    @ValueSource(strings = {"0.00", "99999999.99"})
    @DisplayName("reviseTotalAmount() accepts both limits and preserves the paid status")
    void reviseTotalAmount_ensures_new_amount_and_unchanged_status(String amount) {
      Invoice invoice = createIssuedInvoice().paid();
      invoice.clearDomainEvents();
      BigDecimal revised = new BigDecimal(amount);

      Invoice result = invoice.reviseTotalAmount(revised);

      assertThat(result).isSameAs(invoice);
      assertThat(invoice.getTotalAmount().value()).isEqualTo(revised);
      assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
    }

    @Test
    @DisplayName("reviseTotalAmount() keeps the original amount when only trailing zeros differ")
    void reviseTotalAmount_is_idempotent_for_equivalent_amounts() {
      Invoice invoice = createIssuedInvoice();
      InvoiceTotalAmount original = invoice.getTotalAmount();

      Invoice result = invoice.reviseTotalAmount(new BigDecimal("150.500"));

      assertThat(result).isSameAs(invoice);
      assertThat(invoice.getTotalAmount()).isSameAs(original);
      assertThat(invoice.getDomainEvents()).isEmpty();
    }
  }
}
