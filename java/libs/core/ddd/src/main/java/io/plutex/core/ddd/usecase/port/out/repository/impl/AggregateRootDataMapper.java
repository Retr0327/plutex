package io.plutex.core.ddd.usecase.port.out.repository.impl;

import io.plutex.core.ddd.model.AggregateRoot;

/**
 * {@code AggregateRootDataMapper} maps between an {@link AggregateRoot} and its persistent {@link
 * AggregateRootData}.
 *
 * @param <T> the aggregate root type
 * @param <D> the persistent data type
 */
@SuppressWarnings("rawtypes")
public interface AggregateRootDataMapper<T extends AggregateRoot, D extends AggregateRootData> {
  T toDomain(D data);

  D toData(T aggregate);
}
