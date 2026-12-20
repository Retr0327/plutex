package io.plutex.core.ddd.usecase.port.in.interactor;

/** {@code ExitCode} is an enum for representing the execution status of a use case. */
public enum ExitCode {
  SUCCESS("Success", 0),
  FAILURE("Failure", 1),
  IGNORED("Ignored", 2),
  REJECTED("Rejected", 3);

  private final String string;
  private final int code;

  ExitCode(String string, int code) {
    this.string = string;
    this.code = code;
  }

  public int getCode() {
    return this.code;
  }

  @Override
  public String toString() {
    return this.string;
  }
}
