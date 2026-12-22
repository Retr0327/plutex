package io.plutex.core.message.broker.adapter.in.consumer;

import io.plutex.core.message.controller.adapter.in.MessageController;
import java.util.Objects;

public final class Delivery<Message> implements AutoCloseable {
  /** What to do after the last failed attempt and the dead-letter callback. */
  public enum OnExhaustion {
    ACKNOWLEDGE,
    REQUEUE
  }

  private enum State {
    OPEN,
    ACKNOWLEDGED,
    RETRY
  }

  private final Message message;
  private final Runnable acknowledge;
  private final Runnable retry;
  private State state = State.OPEN;

  public Delivery(Message message, Runnable acknowledge, Runnable retry) {
    this.message = Objects.requireNonNull(message);
    this.acknowledge = Objects.requireNonNull(acknowledge);
    this.retry = Objects.requireNonNull(retry);
  }

  public Message message() {
    return message;
  }

  public void acknowledge() {
    settle(State.ACKNOWLEDGED, acknowledge);
  }

  public void retry() {
    settle(State.RETRY, retry);
  }

  boolean isAcknowledged() {
    return state == State.ACKNOWLEDGED;
  }

  private void settle(State decision, Runnable action) {
    if (state != State.OPEN) {
      throw new IllegalStateException("Delivery already settled");
    }
    // A failed ACK write can still have reached the broker.
    state = decision;
    action.run();
  }

  @Override
  public void close() {
    if (state == State.OPEN) {
      retry();
    }
  }

  public static <Message> MessageController<Delivery<Message>> direct(
      MessageController<Message> controller) {
    Objects.requireNonNull(controller);
    return delivery -> {
      controller.execute(delivery.message());
      delivery.acknowledge();
    };
  }
}
