package io.plutex.core.ddd.usecase.port.out.repository.impl;

import io.plutex.core.ddd.model.AggregateRoot;

/**
 * {@code VersionedAggregateRootData} extends {@link AggregateRootData} with a writable version for
 * optimistic locking.
 *
 * @param <ID> the type of the row identifier
 */
public interface VersionedAggregateRootData<ID> extends AggregateRootData<ID> {
  @Override
  long getVersion();

  VersionedAggregateRootData<ID> setVersion(long version);

  default boolean isPersisted() {
    return getVersion() > AggregateRoot.NO_VERSION;
  }

  default long getNextVersion() {
    return Math.incrementExact(getVersion());
  }
}
