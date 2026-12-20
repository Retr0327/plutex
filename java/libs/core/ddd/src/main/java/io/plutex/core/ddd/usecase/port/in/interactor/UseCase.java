package io.plutex.core.ddd.usecase.port.in.interactor;

/**
 * {@code UseCase} is an interface for representing a use case in clean architecture.
 *
 * @param <I> the type parameter for representing a use case input
 * @param <O> the type parameter for representing a use case output
 */
@SuppressWarnings("rawtypes")
public interface UseCase<I extends Input, O extends Output> {
  O execute(I input) throws UseCaseFailureException;
}
