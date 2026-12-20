package io.plutex.core.ddd.cqrs.usecase.command;

import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.Input;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCase;

/**
 * {@code Command} is an in-port {@link UseCase} representing the write side of CQRS—a command
 * operation to change the state of one or more aggregates and to report the result of that change
 * back to its caller.
 *
 * @param <I> the type parameter for representing a use case input
 * @param <O> the type parameter for representing a use case output; it must be a {@link
 *     DefaultOutput} or one of its subtypes
 */
@SuppressWarnings("rawtypes")
public interface Command<I extends Input, O extends DefaultOutput> extends UseCase<I, O> {}
