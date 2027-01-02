package io.plutex.integration.message.testing.internal.inbox;

import io.plutex.integration.message.api.inbox.InboxStatusCode;
import io.plutex.integration.message.testing.api.inbox.InboxAssertions;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;

final class JdbcInboxAssertions implements InboxAssertions {
  private final JdbcTemplate jdbc;

  JdbcInboxAssertions(DataSource dataSource) {
    this.jdbc = new JdbcTemplate(Objects.requireNonNull(dataSource));
  }

  @Override
  public void assertProcessed(UUID eventId, String consumer) {
    assertEntry(
        eventId,
        consumer,
        "PROCESSED with completed_at",
        entry ->
            entry.status() == InboxStatusCode.PROCESSED && Objects.nonNull(entry.completedAt()));
  }

  @Override
  public void assertRetryWaiting(UUID eventId, String consumer, int attemptCount) {
    assertEntry(
        eventId,
        consumer,
        "RETRY_WAIT with next_retry_at and attempt_count=" + attemptCount,
        entry ->
            entry.status() == InboxStatusCode.RETRY_WAIT
                && Objects.nonNull(entry.nextRetryAt())
                && entry.attemptCount() == attemptCount);
  }

  @Override
  public void assertQuarantined(UUID eventId, String consumer, int attemptCount) {
    assertEntry(
        eventId,
        consumer,
        "QUARANTINED with quarantined_at and attempt_count=" + attemptCount,
        entry ->
            entry.status() == InboxStatusCode.QUARANTINED
                && Objects.nonNull(entry.quarantinedAt())
                && entry.attemptCount() == attemptCount);
  }

  @Override
  public void assertNoEntry(UUID eventId, String consumer) {
    var entries = find(eventId, consumer);
    if (!entries.isEmpty()) {
      throw new AssertionError(
          "Expected no inbox entry for %s / %s, found %s".formatted(eventId, consumer, entries));
    }
  }

  private void assertEntry(
      UUID eventId, String consumer, String expected, Predicate<Entry> matches) {
    var entries = find(eventId, consumer);
    if (entries.size() != 1 || !matches.test(entries.getFirst())) {
      throw new AssertionError(
          "Expected one inbox entry for %s / %s in %s, found %s"
              .formatted(eventId, consumer, expected, entries));
    }
  }

  private List<Entry> find(UUID eventId, String consumer) {
    return jdbc.query(
        """
        SELECT status, attempt_count, completed_at, next_retry_at, quarantined_at
        FROM inbox
        WHERE event_id = ? AND consumer = ?
        """,
        (row, index) ->
            new Entry(
                InboxStatusCode.fromValue(row.getInt("status")),
                row.getInt("attempt_count"),
                row.getObject("completed_at", Long.class),
                row.getObject("next_retry_at", Long.class),
                row.getObject("quarantined_at", Long.class)),
        eventId.toString(),
        Objects.requireNonNull(consumer));
  }

  private record Entry(
      InboxStatusCode status,
      int attemptCount,
      Long completedAt,
      Long nextRetryAt,
      Long quarantinedAt) {}
}
