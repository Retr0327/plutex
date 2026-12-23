package io.plutex.integration.message.testing.internal.outbox;

import io.plutex.core.ddd.model.InternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.integration.message.testing.api.outbox.OutboxAssertions;
import java.util.Objects;
import java.util.UUID;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;

final class JdbcOutboxAssertions implements OutboxAssertions {
  private final JdbcTemplate jdbc;
  private final DomainEventMapper domainEventMapper;

  JdbcOutboxAssertions(DataSource dataSource, DomainEventMapper domainEventMapper) {
    this.jdbc = new JdbcTemplate(Objects.requireNonNull(dataSource));
    this.domainEventMapper = Objects.requireNonNull(domainEventMapper);
  }

  @Override
  public <T extends InternalDomainEvent> T assertPending(Class<T> type, String aggregateId) {
    String eventType = domainEventMapper.typeOf(type);
    var events =
        jdbc.query(
            """
            SELECT event_id, payload, metadata
            FROM outbox
            WHERE event_type = ?
              AND aggregate_id = ?
              AND published_at IS NULL
            """,
            (row, index) -> {
              var data =
                  new DomainEventData(
                      UUID.fromString(row.getString("event_id")),
                      eventType,
                      "application/json",
                      row.getBytes("payload"),
                      row.getBytes("metadata"));
              T event = domainEventMapper.toDomain(data, type);
              if (!event.id().equals(data.id())) {
                throw new AssertionError("Payload ID differs from outbox event_id " + data.id());
              }
              return event;
            },
            eventType,
            aggregateId);
    if (events.size() != 1) {
      throw new AssertionError(
          "Expected one pending " + eventType + " for " + aggregateId + ", found " + events.size());
    }
    return events.get(0);
  }

  @Override
  public void assertPublished(UUID eventId) {
    Integer count =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM outbox WHERE event_id = ? AND published_at IS NOT NULL",
            Integer.class,
            eventId.toString());
    if (!Integer.valueOf(1).equals(count)) {
      throw new AssertionError("Expected published outbox event " + eventId);
    }
  }
}
