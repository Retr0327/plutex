package io.plutex.billing.invoice.entity;

import io.plutex.billing.order.entity.OrderId;
import io.plutex.core.dbc.Contract;
import io.plutex.core.ddd.model.AggregateRoot;
import io.plutex.core.ddd.model.DateProvider;
import io.plutex.core.ddd.model.InternalDomainEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class Invoice extends AggregateRoot<InvoiceId, InternalDomainEvent> {
  private InvoiceId id;
  private OrderId orderId;
  private InvoiceNumber invoiceNumber;
  private InvoiceStatus status;
  private InvoiceTotalAmount totalAmount;
  private Instant issuedAt;

  protected Invoice(
      InvoiceId id,
      OrderId orderId,
      InvoiceNumber invoiceNumber,
      InvoiceStatus status,
      InvoiceTotalAmount totalAmount,
      Instant issuedAt) {
    super();
    this.id = id;
    this.orderId = orderId;
    this.invoiceNumber = invoiceNumber;
    this.status = status;
    this.totalAmount = totalAmount;
    this.issuedAt = issuedAt;
  }

  public record CreateArgs(String orderId, String invoiceNumber, BigDecimal totalAmount) {}

  public static Invoice create(CreateArgs args) {
    Contract.requireNotNull("args", args);
    Contract.requireNotNull("orderId", args.orderId());
    Contract.requireNotNull("invoiceNumber", args.invoiceNumber());
    Contract.requireNotNull("totalAmount", args.totalAmount());

    InvoiceId id = InvoiceId.create();
    OrderId orderId = OrderId.valueOf(args.orderId());
    InvoiceNumber invoiceNumber = InvoiceNumber.valueOf(args.invoiceNumber());
    InvoiceTotalAmount totalAmount = InvoiceTotalAmount.valueOf(args.totalAmount());
    Instant now = DateProvider.now();

    Invoice invoice =
        new Invoice(id, orderId, invoiceNumber, InvoiceStatus.ISSUED, totalAmount, now);

    invoice.ensureInvariant();

    String snapshot = InvoiceSnapshot.from(invoice).toJson();
    invoice.apply(
        new InvoiceEvents.InvoiceCreated(
            id,
            orderId,
            invoiceNumber,
            invoice.status,
            totalAmount,
            now,
            UUID.randomUUID(),
            now,
            Map.of(InvoiceSnapshot.SNAPSHOT, snapshot)));

    Contract.ensure("New invoice is issued", invoice::_invoiceIssued);
    Contract.ensure(
        String.format("Order id is '%s'", orderId), () -> invoice._orderIdMatches(orderId));
    Contract.ensure(
        String.format("Invoice number is '%s'", invoiceNumber),
        () -> invoice._invoiceNumberMatches(invoiceNumber));
    Contract.ensure(
        String.format("Invoice total amount is '%s'", totalAmount),
        () -> invoice._totalAmountMatches(totalAmount));
    Contract.ensure("Issued at matches creation time", () -> invoice._issuedAtMatches(now));
    Contract.ensure(
        "An InvoiceCreated event is generated correctly", invoice::_invoiceCreatedEventGenerated);
    return invoice;
  }

  public record ReconstituteArgs(
      Long id,
      String orderId,
      String invoiceNumber,
      Integer status,
      BigDecimal totalAmount,
      long issuedAt) {}

  public static Invoice reconstitute(ReconstituteArgs args) {
    Contract.requireNotNull("args", args);

    InvoiceId id = InvoiceId.valueOf(args.id());
    OrderId orderId = OrderId.valueOf(args.orderId());
    InvoiceNumber invoiceNumber = InvoiceNumber.valueOf(args.invoiceNumber());
    InvoiceStatus status = InvoiceStatus.valueOf(args.status());
    InvoiceTotalAmount totalAmount = InvoiceTotalAmount.valueOf(args.totalAmount());
    Instant issuedAt = Instant.ofEpochMilli(args.issuedAt());

    Invoice invoice = new Invoice(id, orderId, invoiceNumber, status, totalAmount, issuedAt);

    invoice.ensureInvariant();

    Contract.ensure(
        String.format("Invoice status is '%s'", status), () -> invoice._statusMatches(status));
    Contract.ensure(
        String.format("Invoice total amount is '%s'", totalAmount),
        () -> invoice._totalAmountMatches(totalAmount));
    Contract.ensure("Restoring an invoice records no events", invoice::_noEventsRecorded);
    return invoice;
  }

  @Override
  public InvoiceId getId() {
    return id;
  }

  public OrderId getOrderId() {
    return orderId;
  }

  public InvoiceNumber getInvoiceNumber() {
    return invoiceNumber;
  }

  public InvoiceStatus getStatus() {
    return status;
  }

  public boolean isPaid() {
    return status == InvoiceStatus.PAID;
  }

  public InvoiceTotalAmount getTotalAmount() {
    return totalAmount;
  }

  public Instant getIssuedAt() {
    return issuedAt;
  }

  public Invoice paid() {
    ensureInvariant();

    if (isPaid()) {
      return this;
    }

    int previousEventCount = getDomainEventSize();
    InvoiceTotalAmount previousAmount = totalAmount;
    Instant now = DateProvider.now();
    String previousSnapshot = InvoiceSnapshot.from(this).toJson();

    this.status = InvoiceStatus.PAID;

    ensureInvariant();

    String snapshot = InvoiceSnapshot.from(this).toJson();
    apply(
        new InvoiceEvents.InvoicePaid(
            id,
            orderId,
            invoiceNumber,
            status,
            totalAmount,
            issuedAt,
            UUID.randomUUID(),
            now,
            Map.of(
                InvoiceSnapshot.PREVIOUS_SNAPSHOT,
                previousSnapshot,
                InvoiceSnapshot.SNAPSHOT,
                snapshot)));

    Contract.ensure("Invoice is paid", this::_invoicePaid);
    Contract.ensure(
        String.format("Invoice total amount remains '%s'", previousAmount),
        () -> _totalAmountMatches(previousAmount));
    Contract.ensure(
        "One InvoicePaid event is recorded for this invoice",
        () -> _invoicePaidEventGenerated(previousEventCount, now));
    return this;
  }

  public Invoice reviseTotalAmount(BigDecimal amount) {
    Contract.requireNotNull("amount", amount);
    ensureInvariant();

    InvoiceTotalAmount newAmount = InvoiceTotalAmount.valueOf(amount);
    if (Objects.equals(totalAmount, newAmount)) {
      return this;
    }

    InvoiceStatus previousStatus = status;

    this.totalAmount = newAmount;

    ensureInvariant();

    Contract.ensure(
        String.format("Invoice total amount is '%s'", newAmount),
        () -> _totalAmountMatches(newAmount));
    Contract.ensure(
        String.format("Invoice status remains '%s'", previousStatus),
        () -> _statusMatches(previousStatus));
    return this;
  }

  protected void ensureInvariant() {
    Contract.invariantNotNull("Invoice id", id);
    Contract.invariantNotNull("Order id", orderId);
    Contract.invariantNotNull("Invoice number", invoiceNumber);
    Contract.invariantNotNull("Invoice status", status);
    Contract.invariantNotNull("Total amount", totalAmount);
    Contract.invariantNotNull("Issued at", issuedAt);
  }

  private boolean _invoiceIssued() {
    return status == InvoiceStatus.ISSUED;
  }

  private boolean _invoicePaid() {
    return isPaid();
  }

  private boolean _statusMatches(InvoiceStatus expected) {
    return status == expected;
  }

  private boolean _orderIdMatches(OrderId expected) {
    return Objects.equals(orderId, expected);
  }

  private boolean _invoiceNumberMatches(InvoiceNumber expected) {
    return Objects.equals(invoiceNumber, expected);
  }

  private boolean _totalAmountMatches(InvoiceTotalAmount expected) {
    return Objects.equals(totalAmount, expected);
  }

  private boolean _issuedAtMatches(Instant expected) {
    return Objects.equals(issuedAt, expected);
  }

  private boolean _noEventsRecorded() {
    return getDomainEventSize() == 0;
  }

  private boolean _invoicePaidEventGenerated(int previousEventCount, Instant paidAt) {
    return getDomainEventSize() == previousEventCount + 1
        && getLastDomainEvent().orElse(null) instanceof InvoiceEvents.InvoicePaid event
        && id.equals(event.invoiceId())
        && paidAt.equals(event.occurredOn());
  }

  private boolean _invoiceCreatedEventGenerated() {
    return getDomainEventSize() == 1
        && getLastDomainEvent().orElse(null) instanceof InvoiceEvents.InvoiceCreated event
        && id.equals(event.invoiceId())
        && invoiceNumber.equals(event.invoiceNumber())
        && issuedAt.equals(event.occurredOn());
  }
}
