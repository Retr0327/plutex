package io.plutex.core.ddd.model;

/**
 * {@code EntityId} is a value object for representing entity identity.
 *
 * @param <T> the type parameter for the underlying id value
 */
public interface EntityId<T> extends ValueObject {
  T value();
}
