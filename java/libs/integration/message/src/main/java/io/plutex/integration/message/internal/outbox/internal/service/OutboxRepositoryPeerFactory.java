package io.plutex.integration.message.internal.outbox.internal.service;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.out.repository.impl.RepositoryPeer;
import io.plutex.core.ddd.usecase.port.out.repository.impl.RepositoryPeerException;
import io.plutex.core.ddd.usecase.port.out.repository.impl.outbox.OutboxData;
import io.plutex.core.ddd.usecase.port.out.repository.impl.outbox.OutboxRepositoryPeer;
import io.plutex.integration.message.internal.outbox.internal.persistence.entity.OutboxEntity;
import io.plutex.integration.message.internal.outbox.internal.persistence.jpa.repository.OutboxJpaRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.transaction.support.TransactionOperations;

public final class OutboxRepositoryPeerFactory implements OutboxRepositoryPeer.Factory {
  private final TransactionOperations transaction;
  private final OutboxJpaRepository outboxJpaRepository;

  public OutboxRepositoryPeerFactory(
      TransactionOperations transaction, OutboxJpaRepository outboxJpaRepository) {
    this.transaction = Objects.requireNonNull(transaction);
    this.outboxJpaRepository = Objects.requireNonNull(outboxJpaRepository);
  }

  @Override
  public <D extends OutboxData<K>, K> OutboxRepositoryPeer<D, K> wrap(
      RepositoryPeer<D, K> repositoryPeer) {
    return new Peer<>(repositoryPeer);
  }

  private final class Peer<D extends OutboxData<K>, K> implements OutboxRepositoryPeer<D, K> {
    private final RepositoryPeer<D, K> repositoryPeer;

    Peer(RepositoryPeer<D, K> repositoryPeer) {
      this.repositoryPeer = repositoryPeer;
    }

    @Override
    public Optional<D> findById(K id) {
      return transaction.execute(status -> repositoryPeer.findById(id));
    }

    @Override
    public void save(D data) {
      transaction.executeWithoutResult(status -> write(data, repositoryPeer::save));
    }

    @Override
    public void delete(D data) {
      transaction.executeWithoutResult(status -> write(data, repositoryPeer::delete));
    }

    private void write(D data, Consumer<D> operation) {
      operation.accept(data);

      List<DomainEventData> events = List.copyOf(data.getDomainEventDataList());
      if (events.isEmpty()) {
        return;
      }

      String aggregateId = data.getId().toString();
      String correlationId = UUID.randomUUID().toString();
      long now = Instant.now().getEpochSecond();
      List<OutboxEntity> entities = new ArrayList<>(events.size());

      for (DomainEventData event : events) {
        String payload = new String(event.payload(), StandardCharsets.UTF_8);
        String metadata = new String(event.metadata(), StandardCharsets.UTF_8);
        validate(event, payload, metadata);

        entities.add(
            new OutboxEntity()
                .setEventId(event.id().toString())
                .setAggregateId(aggregateId)
                .setEventType(event.eventType())
                .setPayload(payload)
                .setMetadata(metadata)
                .setCorrelationId(correlationId)
                .setCreatedAt(now));
      }

      try {
        outboxJpaRepository.saveAll(entities);
      } catch (RuntimeException e) {
        throw new RepositoryPeerException(
            "Failed to append outbox events [aggregateId=%s]".formatted(aggregateId), e);
      }
    }

    private static void validate(DomainEventData event, String payload, String metadata) {
      if (event.eventType().isBlank()) {
        throw new IllegalArgumentException("eventType cannot be blank: " + event.id());
      }
      if (payload.isBlank()) {
        throw new IllegalArgumentException("payload cannot be blank: " + event.id());
      }
      if (metadata.isBlank()) {
        throw new IllegalArgumentException("metadata cannot be blank: " + event.id());
      }
    }
  }
}
