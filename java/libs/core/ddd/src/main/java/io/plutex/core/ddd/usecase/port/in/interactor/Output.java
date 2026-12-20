package io.plutex.core.ddd.usecase.port.in.interactor;

/** {@code Output} is an interface for representing the output after executing the use case. */
public interface Output<E extends Enum<E>> {
  String getMessage();

  Output<E> setMessage(String message);

  ExitCode getExitCode();

  Output<E> setExitCode(ExitCode exitCode);

  E getErrorCode();

  Output<E> setErrorCode(E errorCode);

  Output<E> fail();

  Output<E> succeed();

  Output<E> ignore();

  Output<E> reject();

  String getId();

  Output<E> setId(String id);
}
