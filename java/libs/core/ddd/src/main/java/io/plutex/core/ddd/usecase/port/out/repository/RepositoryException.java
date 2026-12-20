package io.plutex.core.ddd.usecase.port.out.repository;

/**
 * {@code RepositoryException} is the subclass of {@code RuntimeException}. When a {@code
 * Repository} fail to to complete an operation on aggregate root data, {@code RepositoryException}
 * will be thrown.
 */
public class RepositoryException extends RuntimeException {
  public static final String OPTIMISTIC_LOCKING_FAILURE = "Optimistic locking failure";

  public RepositoryException() {
    super();
  }

  public RepositoryException(Exception e) {
    super(e);
  }

  public RepositoryException(String message) {
    super(message);
  }

  public RepositoryException(String message, Throwable cause) {
    super(message, cause);
  }
}
