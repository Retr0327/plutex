package io.plutex.integration.message.testing.api.broker;

/**
 * {@code TestMessageBroker} is an interface for controlling message delivery in tests. Published
 * messages remain queued until {@link #drain()} is called.
 */
public interface TestMessageBroker {
  /** Counts all messages published since the last reset, including delivered messages. */
  int size();

  /**
   * Delivers queued messages. Messages published by listeners are delivered in the next round.
   *
   * @throws AssertionError if messages remain queued after 100 rounds in this call
   */
  void drain();

  /** Clears the log, collected events and consumer positions. */
  void reset();
}
