package io.plutex.core.message.controller.adapter.in;

/**
 * Inbound adapter between a message consumer and the code that handles a message (a reactor,
 * notifier, projector, or use case). A message consumer calls {@link #execute(Object)} once for
 * every message it receives, in order.
 *
 * <h2>Reporting success and failure</h2>
 *
 * {@code execute} returns {@code void}, so the only way to tell the consumer that a message could
 * not be handled is to <b>throw an exception</b>:
 *
 * <ul>
 *   <li><b>Returning normally</b> means the message was handled. The consumer settles it (advances
 *       its index, acknowledges, or commits) and moves on to the next message.
 *   <li><b>Throwing any {@link Exception}</b> means handling failed. The consumer calls {@code
 *       execute} again with the same message, in place, waiting between attempts with an
 *       exponential backoff. By default a message is retried 5 times, starting at 100 ms (the poll
 *       timeout for the in-memory consumer) and doubling up to 10 seconds; these settings can be
 *       changed through the consumer's constructor. When the retries are used up, the consumer logs
 *       an error, passes the message and the last exception to its dead-letter handler, settles the
 *       message, and moves on to the next one.
 * </ul>
 *
 * <h2>Use case failures</h2>
 *
 * A use case reports a failure to a message controller by throwing {@link
 * io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException UseCaseFailureException}.
 * The controller lets that exception reach the consumer, which then retries the message as
 * described above. A controller that only delegates needs no code for this, because the exception
 * simply propagates:
 *
 * <pre>{@code
 * public void execute(DomainEventData message) {
 *     reactor.execute(message); // a UseCaseFailureException propagates to the consumer
 * }
 * }</pre>
 *
 * <ul>
 *   <li>The controller must not swallow {@link
 *       io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException
 *       UseCaseFailureException}; a caught exception makes the consumer treat the message as
 *       handled. It may let the exception propagate as it is or wrap it in a {@link
 *       MessageControllerException}.
 *   <li>The controller does not inspect the output returned by the use case. An output is not a
 *       failure signal for the consumer, whatever its exit code is: a use case that needs a message
 *       to be retried must throw {@link
 *       io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException
 *       UseCaseFailureException}.
 *   <li>Do <b>not</b> throw for messages the controller is not interested in (for example an event
 *       type it does not handle). Throwing would make the consumer retry a message that needs no
 *       further work.
 * </ul>
 *
 * <h2>Consequences of retrying</h2>
 *
 * <ul>
 *   <li><b>Implementations must be idempotent.</b> A retry calls {@code execute} again with the
 *       same message, so every step that already succeeded in an earlier attempt runs again.
 *   <li><b>Retries block later messages.</b> To keep the message order, the consumer handles no
 *       later message from the same source (partition, queue, or subscription) until the failing
 *       one succeeds or is given up.
 *   <li><b>Every exception is retried.</b> The consumer does not distinguish exception types, so a
 *       failure that a retry cannot fix still uses up all the retries before the message reaches
 *       the dead-letter handler.
 * </ul>
 *
 * @param <Message> the type of message delivered by the consumer
 * @see MessageControllerException
 */
@FunctionalInterface
public interface MessageController<Message> {
  /**
   * Handles one message.
   *
   * <p>Return normally when the message has been handled, including when it was deliberately
   * ignored. Throw an exception when handling failed and the message should be retried and, after
   * the retries are used up, passed to the consumer's dead-letter handler. See the class
   * description for the full contract.
   *
   * @param message the message to handle; the same instance is passed again on a retry
   * @throws RuntimeException when the message could not be handled, for example the {@link
   *     io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException
   *     UseCaseFailureException} thrown by the use case or a {@link MessageControllerException}
   */
  void execute(Message message);
}
