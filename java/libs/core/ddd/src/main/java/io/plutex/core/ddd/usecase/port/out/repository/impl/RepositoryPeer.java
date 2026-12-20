package io.plutex.core.ddd.usecase.port.out.repository.impl;

import java.util.Optional;

/**
 * {@code RepositoryPeer} is an interface for {@link
 * io.plutex.core.ddd.usecase.port.out.repository.Repository Repository} to access aggregate with
 * {@link AggregateRootData}.
 *
 * @param <D> the type parameter for representing aggregate root data
 * @param <ID> the type parameter for representing aggregate id
 */
public interface RepositoryPeer<D extends AggregateRootData<ID>, ID> {
  Optional<D> findById(ID id) throws RepositoryPeerException;

  void save(D data) throws RepositoryPeerException;

  void delete(D data) throws RepositoryPeerException;
  ;
}
