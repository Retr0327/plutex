package io.plutex.billing.invoice.usecase.port.out;

import io.plutex.core.ddd.usecase.port.out.repository.impl.outbox.OutboxData;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;

@Entity
@Table(name = "invoices")
public class InvoiceData extends OutboxData<Long> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 36)
  private String orderId;

  @Column(nullable = false, unique = true, length = 50)
  private String invoiceNumber;

  @Column(nullable = false)
  private Integer status;

  @Column(nullable = false, precision = 10, scale = 2)
  private BigDecimal totalAmount;

  @Column(nullable = false, updatable = false)
  private Long issuedAt;

  @Override
  public boolean isPersisted() {
    return Objects.nonNull(id);
  }

  @Override
  public Long getId() {
    return id;
  }

  public String getOrderId() {
    return orderId;
  }

  public String getInvoiceNumber() {
    return invoiceNumber;
  }

  public Integer getStatus() {
    return status;
  }

  public BigDecimal getTotalAmount() {
    return totalAmount;
  }

  public Long getIssuedAt() {
    return issuedAt;
  }

  public InvoiceData setId(Long id) {
    this.id = id;
    return this;
  }

  public InvoiceData setOrderId(String orderId) {
    this.orderId = orderId;
    return this;
  }

  public InvoiceData setInvoiceNumber(String invoiceNumber) {
    this.invoiceNumber = invoiceNumber;
    return this;
  }

  public InvoiceData setStatus(Integer status) {
    this.status = status;
    return this;
  }

  public InvoiceData setTotalAmount(BigDecimal totalAmount) {
    this.totalAmount = totalAmount;
    return this;
  }

  public InvoiceData setIssuedAt(Long issuedAt) {
    this.issuedAt = issuedAt;
    return this;
  }
}
