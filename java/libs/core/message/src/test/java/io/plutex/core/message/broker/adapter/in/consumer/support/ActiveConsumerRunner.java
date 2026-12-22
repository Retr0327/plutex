package io.plutex.core.message.broker.adapter.in.consumer.support;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.plutex.core.message.broker.adapter.in.consumer.ActiveMessageConsumer;
import java.time.Duration;
import java.util.concurrent.FutureTask;

/** Runs the real poll loop and surfaces any unexpected worker exception on the test thread. */
public final class ActiveConsumerRunner implements AutoCloseable {
  private final ActiveMessageConsumer<?> consumer;
  private final FutureTask<Void> task;
  private final Thread thread;

  public ActiveConsumerRunner(ActiveMessageConsumer<?> consumer) {
    this.consumer = consumer;
    task = new FutureTask<>(consumer, null);
    thread = Thread.ofVirtual().name("test-consumer").start(task);
  }

  public boolean isConsuming() {
    return !task.isDone();
  }

  @Override
  public void close() throws Exception {
    try {
      consumer.close();
      assertTrue(thread.join(Duration.ofSeconds(3)), "consumer did not stop after close()");
      task.get();
    } finally {
      task.cancel(true);
    }
  }
}
