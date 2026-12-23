package io.plutex.billing.invoice.usecase.port;

import io.plutex.billing.invoice.entity.Invoice;
import io.plutex.billing.invoice.usecase.port.out.InvoiceData;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.ddd.usecase.port.out.repository.impl.AggregateRootDataMapper;
import java.util.Objects;

public final class InvoiceMapper implements AggregateRootDataMapper<Invoice, InvoiceData> {
  private final DomainEventMapper domainEventMapper;

  public InvoiceMapper(DomainEventMapper domainEventMapper) {
    this.domainEventMapper = Objects.requireNonNull(domainEventMapper);
  }

  @Override
  public Invoice toDomain(InvoiceData invoiceData) {
    Objects.requireNonNull(invoiceData);

    Invoice invoice =
        Invoice.reconstitute(
            new Invoice.ReconstituteArgs(
                invoiceData.getId(),
                invoiceData.getOrderId(),
                invoiceData.getInvoiceNumber(),
                invoiceData.getStatus(),
                invoiceData.getTotalAmount(),
                invoiceData.getIssuedAt()));

    invoice.clearDomainEvents();
    return invoice;
  }

  @Override
  public InvoiceData toData(Invoice invoice) {
    Objects.requireNonNull(invoice);

    InvoiceData invoiceData = new InvoiceData();
    if (invoice.getId().isPersisted()) {
      invoiceData.setId(invoice.getId().value());
    }

    invoiceData
        .setOrderId(invoice.getOrderId().value())
        .setInvoiceNumber(invoice.getInvoiceNumber().value())
        .setStatus(invoice.getStatus().value())
        .setTotalAmount(invoice.getTotalAmount().value())
        .setIssuedAt(invoice.getIssuedAt().toEpochMilli());

    invoiceData.setDomainEventDataList(domainEventMapper.toData(invoice.getDomainEvents()));
    return invoiceData;
  }
}
