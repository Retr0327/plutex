package io.plutex.core.ddd.cqrs.usecase.query;

import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.Input;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCase;

/**
 * A {@code Materializer} is an in-port {@link UseCase} on the read side of CQRS that persists
 * projection results for a {@link Query} to read. On receiving an internal/external domain event,
 * it creates, updates, or deletes the affected {@link
 * io.plutex.core.ddd.cqrs.entity.query.ReadModel ReadModel} in the query database.
 *
 * <p>A typical {@code Materializer} orchestrates materialization in three steps.
 *
 * <ol>
 *   <li>It loads the current read model, if any, through an {@link Archive}.
 *   <li>It passes the event to a {@link io.plutex.core.ddd.cqrs.entity.query.Projector Projector}.
 *       For incremental updates, it also passes the current read model. The {@code Projector}
 *       computes the read model's next state.
 *   <li>Through the {@code Archive}, it saves the result or deletes the read model.
 * </ol>
 *
 * <p>Each collaborator has a distinct responsibility and thus a distinct reason to change. The
 * {@code Projector} in the entities layer <em>computes the read model</em>. The {@code
 * Materializer} in the use cases layer <em>orchestrates materialization</em> to make the read model
 * available to queries. The {@code Archive} handles <em>persistence</em>.
 *
 * <p>A {@code Materializer} must not contain projection rules, invoke an aggregate's business
 * behavior, modify the write model, or depend on a concrete database. It must access the query
 * database only through an {@code Archive}.
 *
 * <p>{@code Materializer}, {@link io.plutex.core.ddd.usecase.port.in.interactor.Reactor Reactor},
 * and {@code Notifier} all extend {@link UseCase} directly and react to internal/external domain
 * events. A {@code Reactor} applies business rules and may change the write model. A {@code
 * Notifier} publishes the event to other bounded contexts. A {@code Materializer} keeps a read
 * model up to date.
 *
 * <p>A domain event triggers the {@code Materializer} without a direct call from a {@code Command}.
 * A command therefore need not know which read models depend on it. New read models require no
 * changes to existing commands. A {@code Materializer} that needs no dedicated input type may use
 * the shared {@link io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput
 * DomainEventDataInput}.
 *
 * <p>A {@code Materializer} may receive the same event more than once, so it must handle events
 * idempotently. The {@code ReadModel} carries a deduplication record for this purpose.
 *
 * @param <I> the type parameter for representing a use case input, usually one that carries the
 *     internal/external domain event to be materialized
 * @param <O> the type parameter for representing a use case output; it must be a {@link
 *     DefaultOutput} or one of its subtypes
 * @see Archive
 * @see Query
 */
@SuppressWarnings("rawtypes")
public interface Materializer<I extends Input, O extends DefaultOutput> extends UseCase<I, O> {}
