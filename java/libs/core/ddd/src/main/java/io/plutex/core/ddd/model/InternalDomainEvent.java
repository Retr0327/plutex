package io.plutex.core.ddd.model;

public interface InternalDomainEvent extends DomainEvent {
  /** The domain event which is created when initializing object. */
  interface ConstructionEvent extends InternalDomainEvent {}

  /** The domain event which is created when deleting object. */
  interface DestructionEvent extends InternalDomainEvent {}
}
