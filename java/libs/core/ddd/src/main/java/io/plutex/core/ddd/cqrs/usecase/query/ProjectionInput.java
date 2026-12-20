package io.plutex.core.ddd.cqrs.usecase.query;

/** {@code ProjectionInput} is a marker interface to represent input data of {@code Projection}. */
public interface ProjectionInput {
  static NullInput ofNull() {
    return new NullInput();
  }

  final class NullInput implements ProjectionInput {}
}
