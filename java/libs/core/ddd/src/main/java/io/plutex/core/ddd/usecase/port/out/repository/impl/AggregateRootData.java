package io.plutex.core.ddd.usecase.port.out.repository.impl;

import io.plutex.core.ddd.model.AggregateRoot;

/**
 * {@code AggregateRootData} represents the row data for an {@link AggregateRoot} stored through a
 * {@link RepositoryPeer}. By default, {@link #getVersion()} returns {@link
 * AggregateRoot#NO_VERSION}.
 *
 * @param <ID> the type of the row identifier
 */
public interface AggregateRootData<ID> {
  ID getId();

  boolean isPersisted();

  default long getVersion() {
    return AggregateRoot.NO_VERSION;
  }
}
