package io.plutex.core.ddd.cqrs.entity.query;

/**
 * {@code ReadModel} is the base class for representing a complete query-side model: the product of
 * a projection, and the unit that an {@link io.plutex.core.ddd.cqrs.usecase.query.Archive Archive}
 * saves into and loads from the query database.
 *
 * <p>A read model is built and kept up to date by a {@link Projector} out of the domain facts and
 * events produced on the command side. Its shape follows the query it has to answer rather than the
 * way the command side keeps its data, so it is free to denormalize, to pre-compute, and to combine
 * facts coming from more than one source. A burndown chart, a cumulative flow diagram, and a lead
 * time distribution chart are read models.
 *
 * <p>A read model is composed of {@link ReadValue}s, which are stored and loaded only as part of
 * the read model that owns them.
 *
 * @see Projector
 * @see ReadValue
 */
public interface ReadModel {}
