package io.plutex.core.message.broker.adapter.in.consumer.support;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public final class RecordingHandler {
  private final String failingId;
  private final AtomicInteger failuresLeft;
  private final List<Attempt> attempts = new CopyOnWriteArrayList<>();

  private RecordingHandler(String failingId, int failures) {
    this.failingId = failingId;
    failuresLeft = new AtomicInteger(failures);
  }

  public static RecordingHandler failingTimes(String id, int failures) {
    return new RecordingHandler(id, failures);
  }

  public static RecordingHandler alwaysFailing(String id) {
    return failingTimes(id, Integer.MAX_VALUE);
  }

  public void handle(String id) {
    var failure =
        failingId.equals(id) && failuresLeft.getAndDecrement() > 0
            ? new IllegalStateException("handler fails on " + id)
            : null;
    attempts.add(new Attempt(id, System.nanoTime(), failure));
    if (Objects.nonNull(failure)) {
      throw failure;
    }
  }

  public List<String> calls() {
    return attempts.stream().map(Attempt::id).toList();
  }

  public List<String> successes() {
    return attempts.stream().filter(a -> Objects.isNull(a.failure())).map(Attempt::id).toList();
  }

  public int failureCount() {
    return (int) attempts.stream().filter(a -> Objects.nonNull(a.failure())).count();
  }

  public IllegalStateException lastFailure() {
    return attempts.stream().filter(a -> Objects.nonNull(a.failure())).toList().getLast().failure();
  }

  public Duration firstRetryDelay() {
    var failed = attempts.stream().filter(a -> Objects.nonNull(a.failure())).toList();
    return Duration.ofNanos(failed.get(1).started() - failed.getFirst().started());
  }

  private record Attempt(String id, long started, IllegalStateException failure) {}
}
