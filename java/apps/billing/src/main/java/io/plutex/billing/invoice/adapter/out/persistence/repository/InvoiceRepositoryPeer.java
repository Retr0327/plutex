package io.plutex.billing.invoice.adapter.out.persistence.repository;

import io.plutex.billing.invoice.adapter.out.persistence.jpa.InvoiceJpaRepository;
import io.plutex.billing.invoice.usecase.port.out.InvoiceData;
import io.plutex.core.common.json.Json;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.out.repository.impl.RepositoryPeer;
import io.plutex.core.ddd.usecase.port.out.repository.impl.RepositoryPeerException;
import io.plutex.integration.rdb.api.CreatedSerialIdHolder;
import java.util.Objects;
import java.util.Optional;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.node.ObjectNode;

public class InvoiceRepositoryPeer implements RepositoryPeer<InvoiceData, Long> {
  private final InvoiceJpaRepository invoiceJpaRepository;
  private final CreatedSerialIdHolder createdSerialIdHolder;

  public InvoiceRepositoryPeer(
      InvoiceJpaRepository invoiceJpaRepository, CreatedSerialIdHolder createdSerialIdHolder) {
    this.invoiceJpaRepository = Objects.requireNonNull(invoiceJpaRepository);
    this.createdSerialIdHolder = Objects.requireNonNull(createdSerialIdHolder);
  }

  @Override
  public Optional<InvoiceData> findById(Long id) {
    try {
      return Objects.isNull(id) ? Optional.empty() : invoiceJpaRepository.findById(id);
    } catch (DataAccessException e) {
      throw new RepositoryPeerException("Failed to get invoice [invoiceId=%d]".formatted(id), e);
    }
  }

  @Override
  @Transactional
  public void save(InvoiceData invoiceData) {
    boolean isNew = !invoiceData.isPersisted();
    InvoiceData saved;
    try {
      saved = invoiceJpaRepository.save(invoiceData);
    } catch (DataAccessException e) {
      throw new RepositoryPeerException(
          "Failed to save invoice [invoiceId=%d]".formatted(invoiceData.getId()), e);
    }

    if (isNew) {
      Long id = saved.getId();
      bindInvoiceId(invoiceData, id);
      createdSerialIdHolder.put(InvoiceData.class, id);
    }
  }

  @Override
  @Transactional
  public void delete(InvoiceData invoiceData) {
    try {
      invoiceJpaRepository.delete(invoiceData);
    } catch (DataAccessException e) {
      throw new RepositoryPeerException(
          "Failed to delete invoice [invoiceId=%d]".formatted(invoiceData.getId()), e);
    }
  }

  // Trade-off: without a counter table, bind the invoice ID to pending events after INSERT.
  private static void bindInvoiceId(InvoiceData data, Long id) {
    var eventsWithInvoiceId =
        data.getDomainEventDataList().stream()
            .map(
                event -> {
                  var payload = Json.readTree(event.payload());
                  if (!(payload.get("invoiceId") instanceof ObjectNode invoiceId)) {
                    return event;
                  }

                  var value = invoiceId.path("value");
                  if (!value.isIntegralNumber()
                      || !value.canConvertToLong()
                      || value.longValue() != 0L) {
                    return event;
                  }

                  invoiceId.put("value", id);
                  var metadata = (ObjectNode) payload.get("metadata");
                  for (var field : metadata.properties()) {
                    var raw = field.getValue();
                    if (!raw.isString() || !raw.stringValue().stripLeading().startsWith("{")) {
                      continue;
                    }

                    if (!(Json.readTree(raw.stringValue()) instanceof ObjectNode snapshot)) {
                      continue;
                    }

                    var snapshotId = snapshot.path("id");
                    if (snapshotId.isIntegralNumber()
                        && snapshotId.canConvertToLong()
                        && snapshotId.longValue() == 0L) {
                      snapshot.put("id", id);
                      metadata.put(field.getKey(), Json.asString(snapshot));
                    }
                  }

                  return new DomainEventData(
                      event.id(),
                      event.eventType(),
                      event.contentType(),
                      Json.asBytes(payload),
                      Json.asBytes(metadata));
                })
            .toList();
    data.setDomainEventDataList(eventsWithInvoiceId);
  }
}
