package io.plutex.core.ddd.usecase.port.in.interactor;

/** {@code Input} is a marker interface for representing the input of a use case execution. */
public interface Input {
  final class NullInput implements Input {}

  static NullInput ofNull() {
    return new NullInput();
  }
}
