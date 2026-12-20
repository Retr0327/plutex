package io.plutex.core.ddd.model;

import java.time.Instant;
import java.time.InstantSource;

/**
 * {@code DateProvider} unifies time provider for domain events and auditing, and supports fixed
 * time for testing.
 */
public final class DateProvider {
  private static volatile InstantSource source = InstantSource.system();

  private DateProvider() {}

  public static Instant now() {
    return source.instant();
  }

  public static void useFixedInstant(Instant instant) {
    source = InstantSource.fixed(instant);
  }

  public static void useSystemTime() {
    source = InstantSource.system();
  }
}
