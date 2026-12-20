package io.plutex.core.ddd.usecase.port.out.repository.impl.outbox;

import io.plutex.core.ddd.usecase.port.out.repository.impl.RepositoryPeer;

/**
 * {@code OutboxRepositoryPeer} is a {@link RepositoryPeer} for {@link OutboxData}. Each save or
 * delete appends any domain events carried by the row data to the outbox in the same transaction as
 * the row change.
 *
 * @param <D> the aggregate row data type
 * @param <K> the type of the row identifier
 */
public interface OutboxRepositoryPeer<D extends OutboxData<K>, K> extends RepositoryPeer<D, K> {
  /**
   * Creates an {@link OutboxRepositoryPeer} that delegates each save or delete to the supplied
   * {@link RepositoryPeer} and appends any domain events to the outbox in the same transaction.
   */
  interface Factory {
    <D extends OutboxData<K>, K> OutboxRepositoryPeer<D, K> wrap(RepositoryPeer<D, K> statePeer);
  }
}
