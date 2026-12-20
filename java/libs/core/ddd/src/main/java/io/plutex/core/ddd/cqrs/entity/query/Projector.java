package io.plutex.core.ddd.cqrs.entity.query;

/**
 * {@code Projector} is an entities-layer building block of the query side. It builds or updates a
 * {@link ReadModel} out of the domain facts and events produced on the command side. Projectors (a
 * burndown chart projector and a cumulative flow diagram projector) are given a fact that has
 * happened—on its own or together with the read model built so far.
 *
 * <p>A {@code Projector}, a pure function, holds the projection logic itself. It works out what the
 * query-side model has to look like afterwards. It neither reads from nor writes to the query
 * database.
 *
 * <p>Loading and saving belong to the use cases layer. That is where the use case that owns the
 * projector fetches the current read model through an {@link
 * io.plutex.core.ddd.cqrs.usecase.query.Archive Archive}, hands it to {@link #project(Object)}, and
 * saves the result back. Keeping the projection logic in the entities layer lets it be unit-tested
 * without any infrastructure and lets the same logic be reused wherever a read model has to be
 * rebuilt.
 *
 * @param <I> the type parameter for representing the projection source, e.g., the domain event to
 *     be projected
 * @param <O> the type parameter for representing the projection result, usually a {@link ReadModel}
 * @see ReadModel
 * @see ReadValue
 */
public interface Projector<I, O> {
  /**
   * Builds or updates a read model from the given source.
   *
   * @param input the projection source, e.g., the domain event to be projected
   * @return the built or updated read model
   */
  O project(I input);
}
