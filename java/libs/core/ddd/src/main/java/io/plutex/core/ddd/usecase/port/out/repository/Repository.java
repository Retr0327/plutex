package io.plutex.core.ddd.usecase.port.out.repository;

import io.plutex.core.ddd.model.AggregateRoot;
import java.util.Optional;

/**
 * {@code Repository} is an interface for the repository pattern in domain-driven design.
 *
 * @param <T> the type parameter for an aggregate root
 * @param <ID> the type parameter for an aggregate id
 */
@SuppressWarnings("rawtypes")
public interface Repository<T extends AggregateRoot, ID> {
  Optional<T> findById(ID id) throws RepositoryException;

  void save(T data) throws RepositoryException;

  void delete(T data) throws RepositoryException;
}
