package io.plutex.core.ddd.cqrs.entity.query;

/**
 * {@code ReadValue} is a marker interface for representing a component object inside a {@link
 * ReadModel} that has value semantics: it is defined by its attributes rather than by an identity,
 * and two read values carrying the same attributes mean the same thing.
 *
 * <p>A read value is never archived on its own. It is saved and loaded only as part of the read
 * model that owns it, and it is discarded and rebuilt with that read model whenever a {@link
 * Projector} projects new domain facts. A lead time or a cycle time carried by a chart is a read
 * value.
 *
 * @see ReadModel
 * @see Projector
 */
public interface ReadValue {}
