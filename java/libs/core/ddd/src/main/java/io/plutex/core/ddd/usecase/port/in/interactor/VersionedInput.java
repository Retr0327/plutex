package io.plutex.core.ddd.usecase.port.in.interactor;

/**
 * {@code VersionedInput} is an interface for representing the input with aggregate root version of
 * use case execution.
 */
public interface VersionedInput extends Input {
  long getVersion();

  void setVersion(long version);
}
