package io.plutex.billing.invoice.entity;

import io.plutex.billing.order.entity.OrderId;
import io.plutex.core.ddd.model.DomainEventTypeMapper;
import io.plutex.core.ddd.model.InternalDomainEvent;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public sealed interface InvoiceEvents extends InternalDomainEvent {
  String MAPPING_TYPE_PREFIX = "internal.billing.InvoiceEvents$";

  InvoiceId invoiceId();

  @Override
  default String source() {
    return invoiceId().toString();
  }

  record InvoiceCreated(
      InvoiceId invoiceId,
      OrderId orderId,
      InvoiceNumber invoiceNumber,
      InvoiceStatus status,
      InvoiceTotalAmount totalAmount,
      Instant issuedAt,
      UUID id,
      Instant occurredOn,
      Map<String, String> metadata)
      implements InvoiceEvents, InternalDomainEvent.ConstructionEvent {

    public InvoiceCreated {
      Objects.requireNonNull(invoiceId);
      Objects.requireNonNull(orderId);
      Objects.requireNonNull(invoiceNumber);
      Objects.requireNonNull(status);
      Objects.requireNonNull(totalAmount);
      Objects.requireNonNull(issuedAt);
      Objects.requireNonNull(id);
      Objects.requireNonNull(occurredOn);
      metadata = Map.copyOf(Objects.requireNonNull(metadata));
    }

    @Override
    public Map<String, String> metadata() {
      return metadata;
    }
  }

  record InvoicePaid(
      InvoiceId invoiceId,
      OrderId orderId,
      InvoiceNumber invoiceNumber,
      InvoiceStatus status,
      InvoiceTotalAmount totalAmount,
      Instant issuedAt,
      UUID id,
      Instant occurredOn,
      Map<String, String> metadata)
      implements InvoiceEvents {

    public InvoicePaid {
      Objects.requireNonNull(invoiceId);
      Objects.requireNonNull(orderId);
      Objects.requireNonNull(invoiceNumber);
      Objects.requireNonNull(status);
      Objects.requireNonNull(totalAmount);
      Objects.requireNonNull(issuedAt);
      Objects.requireNonNull(id);
      Objects.requireNonNull(occurredOn);
      metadata = Map.copyOf(Objects.requireNonNull(metadata));
    }

    @Override
    public Map<String, String> metadata() {
      return metadata;
    }
  }

  static DomainEventTypeMapper mapper() {
    DomainEventTypeMapper mapper = DomainEventTypeMapper.create();
    Set<Class<? extends InvoiceEvents>> eventClasses =
        Set.of(InvoiceCreated.class, InvoicePaid.class);
    for (var eventClass : eventClasses) {
      mapper.put(MAPPING_TYPE_PREFIX + eventClass.getSimpleName(), eventClass);
    }
    return mapper;
  }
}
