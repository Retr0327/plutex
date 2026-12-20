package io.plutex.core.message.controller.adapter.in;

/**
 * Thrown by a {@link MessageController} to tell the message consumer that a message could not be
 * handled. The consumer retries the message and, once the retries are used up, passes the message
 * and this exception to its dead-letter handler. See {@link MessageController} for the contract.
 */
public class MessageControllerException extends RuntimeException {
  /**
   * Wraps an exception raised while the controller was parsing a message or delegating it to the
   * handler, including a {@link
   * io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException UseCaseFailureException}
   * thrown by the use case.
   *
   * @param e the original exception, kept as the cause
   */
  public MessageControllerException(Exception e) {
    super(e);
  }

  /**
   * Reports a failure detected by the controller itself that has no exception of its own, for
   * example a message with a missing or unsupported field.
   *
   * @param e the failure message
   */
  public MessageControllerException(String e) {
    super(e);
  }
}
