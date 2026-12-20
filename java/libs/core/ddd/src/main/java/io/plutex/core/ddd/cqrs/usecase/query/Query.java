package io.plutex.core.ddd.cqrs.usecase.query;

import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.Input;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCase;

/**
 * {@code Query} is an in-port {@link UseCase} representing the read side of CQRS—a query operation
 * to read a read model and to return it to its caller without changing any state.
 *
 * @param <I> the type parameter for query input
 * @param <O> the type parameter for query output; it must be a {@link DefaultOutput} or one of its
 *     subtypes
 */
@SuppressWarnings("rawtypes")
public interface Query<I extends Input, O extends DefaultOutput> extends UseCase<I, O> {}
