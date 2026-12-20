package io.plutex.core.ddd.model;

import java.io.Serializable;

/**
 * {@code Entity} is an interface for representing domain-driven design entity.
 *
 * @param <ID> the type parameter for entity id
 */
public interface Entity<ID> extends Serializable {
  ID getId();
}
