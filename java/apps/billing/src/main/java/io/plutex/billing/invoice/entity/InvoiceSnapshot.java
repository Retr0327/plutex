package io.plutex.billing.invoice.entity;

import io.plutex.core.common.json.Json;
import java.math.BigDecimal;

public record InvoiceSnapshot(
    Long id,
    String orderId,
    String invoiceNumber,
    String status,
    BigDecimal totalAmount,
    long issuedAt) {
  public static final String PREVIOUS_SNAPSHOT = "previousSnapshot";
  public static final String SNAPSHOT = "snapshot";

  public static InvoiceSnapshot from(Invoice invoice) {
    return new InvoiceSnapshot(
        invoice.getId().value(),
        invoice.getOrderId().value(),
        invoice.getInvoiceNumber().value(),
        invoice.getStatus().name(),
        invoice.getTotalAmount().value(),
        invoice.getIssuedAt().toEpochMilli());
  }

  public String toJson() {
    return Json.asString(this);
  }
}
