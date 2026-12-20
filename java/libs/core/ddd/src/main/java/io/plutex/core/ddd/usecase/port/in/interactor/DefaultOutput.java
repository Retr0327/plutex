package io.plutex.core.ddd.usecase.port.in.interactor;

import java.util.Objects;

/**
 * {@code DefaultOutput} is a default implementation of {@link Output} that carries the id, message,
 * and {@link ExitCode} of a use case execution back to its caller. A new instance starts with an
 * empty message and {@code ExitCode.SUCCESS}.
 *
 * <p>The self-referential type parameter {@code T} lets every mutator return the concrete subtype,
 * so subclasses can add their own fluent setters without breaking call chains.
 *
 * @param <T> the concrete subtype returned by the fluent setters
 * @param <E> the enum type for the use case's error codes
 * @see Output
 */
public class DefaultOutput<T extends DefaultOutput<T, E>, E extends Enum<E>> implements Output<E> {
  private String id;
  private String message = "";
  private ExitCode exitCode = ExitCode.SUCCESS;
  private E errorCode;

  protected DefaultOutput() {}

  public static DefaultOutput<?, ?> create() {
    return new DefaultOutput<>();
  }

  public static <T> T create(Class<T> clazz) {
    try {
      return clazz.getDeclaredConstructor().newInstance();
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  @Override
  public String getId() {
    return id;
  }

  @Override
  public T setId(String id) {
    this.id = id;
    return self();
  }

  @Override
  public String getMessage() {
    return message;
  }

  @Override
  public T setMessage(String message) {
    this.message = Objects.requireNonNullElse(message, "");
    return self();
  }

  @Override
  public ExitCode getExitCode() {
    return exitCode;
  }

  @Override
  public T setExitCode(ExitCode exitCode) {
    this.exitCode = Objects.requireNonNull(exitCode, "exitCode");
    return self();
  }

  @Override
  public E getErrorCode() {
    return errorCode;
  }

  @Override
  public T setErrorCode(E errorCode) {
    this.errorCode = Objects.requireNonNull(errorCode, "errorCode");
    return self();
  }

  public boolean isSuccess() {
    return exitCode == ExitCode.SUCCESS;
  }

  public boolean isFailure() {
    return exitCode == ExitCode.FAILURE;
  }

  public boolean isIgnored() {
    return exitCode == ExitCode.IGNORED;
  }

  public boolean isRejected() {
    return exitCode == ExitCode.REJECTED;
  }

  @Override
  public final T fail() {
    return setExitCode(ExitCode.FAILURE);
  }

  @Override
  public final T succeed() {
    return setExitCode(ExitCode.SUCCESS);
  }

  @Override
  public T ignore() {
    return setExitCode(ExitCode.IGNORED);
  }

  @Override
  public T reject() {
    return setExitCode(ExitCode.REJECTED);
  }

  @SuppressWarnings("unchecked")
  private T self() {
    return (T) this;
  }
}
