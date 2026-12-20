package io.plutex.core.ddd.usecase.port.out.repository.impl;

import io.plutex.core.ddd.model.AggregateRoot;
import io.plutex.core.ddd.model.EntityId;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import io.plutex.core.ddd.usecase.port.out.repository.RepositoryException;
import io.plutex.core.ddd.usecase.port.out.repository.impl.outbox.OutboxData;
import io.plutex.core.ddd.usecase.port.out.repository.impl.outbox.OutboxRepositoryPeer;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * {@code AggregateRootDataRepository} maps aggregate roots to and from row data using an {@link
 * AggregateRootDataMapper} and delegates reads and writes to a {@link RepositoryPeer}.
 *
 * <p>A successful save or delete clears the aggregate's pending domain events. A successful save
 * also copies the version from the saved row data to the aggregate.
 *
 * @param <T> the aggregate root type
 * @param <ID> the aggregate root identifier type
 * @param <K> the type of the row identifier wrapped by {@code ID}
 * @param <D> the aggregate row data type
 */
public final class AggregateRootDataRepository<
        T extends AggregateRoot<ID, ?>, ID extends EntityId<K>, K, D extends AggregateRootData<K>>
    implements Repository<T, ID> {

  private final RepositoryPeer<D, K> peer;
  private final AggregateRootDataMapper<T, D> mapper;
  private final boolean peerWritesOutbox;

  private AggregateRootDataRepository(
      RepositoryPeer<D, K> peer, AggregateRootDataMapper<T, D> mapper, boolean peerWritesOutbox) {
    this.peer = Objects.requireNonNull(peer);
    this.mapper = Objects.requireNonNull(mapper);
    this.peerWritesOutbox = peerWritesOutbox;
  }

  /**
   * Creates a repository that delegates aggregate row reads and writes to {@code repositoryPeer}.
   *
   * <p>With a state-only peer, saving or deleting an aggregate requires zero pending domain events.
   * With an {@link OutboxRepositoryPeer}, the mapped outbox record count must equal the aggregate's
   * pending event count. The outbox peer writes the records and the row change in the same
   * transaction. If the count check fails, the repository throws {@link RepositoryException} before
   * calling the peer.
   *
   * @param <K> the type of the row identifier wrapped by {@code ID}
   * @param <ID> the aggregate root identifier type
   * @param <T> the aggregate root type
   * @param <D> the aggregate row data type
   * @param repositoryPeer the peer that reads and writes aggregate rows
   * @param aggregateRootDataMapper the mapper between aggregate roots and row data
   * @return a repository backed by {@code repositoryPeer}
   */
  public static <
          K, ID extends EntityId<K>, T extends AggregateRoot<ID, ?>, D extends AggregateRootData<K>>
      AggregateRootDataRepository<T, ID, K, D> create(
          RepositoryPeer<D, K> repositoryPeer,
          AggregateRootDataMapper<T, D> aggregateRootDataMapper) {
    boolean peerWritesOutbox = repositoryPeer instanceof OutboxRepositoryPeer<?, ?>;
    return new AggregateRootDataRepository<>(
        repositoryPeer, aggregateRootDataMapper, peerWritesOutbox);
  }

  @Override
  public Optional<T> findById(ID id) {
    try {
      return peer.findById(id.value()).map(mapper::toDomain);
    } catch (RepositoryPeerException e) {
      throw new RepositoryException(e.getMessage(), e);
    }
  }

  @Override
  public void save(T aggregate) {
    D saved = write(aggregate, peer::save);
    aggregate.setVersion(saved.getVersion());
    aggregate.clearDomainEvents();
  }

  @Override
  public void delete(T aggregate) {
    write(aggregate, peer::delete);
    aggregate.clearDomainEvents();
  }

  private D write(T aggregate, Consumer<D> operation) {
    D data = mapper.toData(aggregate);
    int pending = aggregate.getDomainEventSize();
    int carried = 0;
    // For an outbox peer, the mapped record count must equal the pending event count.
    // For a state-only peer, the aggregate must have zero pending events.
    if (peerWritesOutbox && data instanceof OutboxData<?> outbox) {
      carried = outbox.getDomainEventDataList().size();
    }
    if (carried != pending) {
      throw new RepositoryException(
          "Domain event count mismatch for %s (pending=%d, outbox=%d)"
              .formatted(aggregate.getClass().getSimpleName(), pending, carried));
    }

    try {
      operation.accept(data);
    } catch (RepositoryPeerException e) {
      throw new RepositoryException(e.getMessage(), e);
    }

    return data;
  }
}
