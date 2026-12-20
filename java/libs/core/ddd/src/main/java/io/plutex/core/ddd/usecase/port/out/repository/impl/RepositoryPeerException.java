package io.plutex.core.ddd.usecase.port.out.repository.impl;

/**
 * {@code RepositoryPeerException} is the subclass of {@code RuntimeException}. When a {@link
 * RepositoryPeer} fail to complete an operation on {@link AggregateRootData}, {@code
 * RepositoryPeerException} will be thrown.
 */
public class RepositoryPeerException extends RuntimeException {
  public static final String OPTIMISTIC_LOCKING_FAILURE = "Optimistic locking failure";

  public RepositoryPeerException() {
    super();
  }

  public RepositoryPeerException(Exception e) {
    super(e);
  }

  public RepositoryPeerException(String message) {
    super(message);
  }

  public RepositoryPeerException(String message, Throwable cause) {
    super(message, cause);
  }
}
