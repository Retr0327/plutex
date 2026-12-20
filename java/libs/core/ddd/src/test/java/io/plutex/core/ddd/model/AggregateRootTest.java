package io.plutex.core.ddd.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public class AggregateRootTest {
  @Test
  public void apply_recordsDomainEvent() {
    var user = new User();
    assertEquals(1, user.getDomainEventSize());
    assertTrue(user.getLastDomainEvent().isPresent());
    assertEquals(((InternalDomainEvent) user.getLastDomainEvent().get()).source(), user.getId());
    assertEquals(
        "UnmodifiableList", user.getDomainEvents().getClass().getSuperclass().getSimpleName());
  }

  @Test
  public void apply_rejectsNullEvent() {
    var user = new User();
    assertThrows(
        IllegalArgumentException.class, () -> user.apply(null), "Domain event cannot be null");
  }

  @Test
  public void getVersion_returnsNoVersionUntilExplicitlySet() {
    var user = new User();
    // Updates the stored version after a successful save.
    assertEquals(AggregateRoot.NO_VERSION, user.getVersion()); // After one event in constructor
    user.apply(new UserRegistered(user.getId(), UUID.randomUUID(), Instant.now(), Map.of()));
    assertEquals(AggregateRoot.NO_VERSION, user.getVersion()); // After second event
    user.setVersion(10);
    assertEquals(10, user.getVersion()); // After manual set
  }

  public static class User extends AggregateRoot<String, UserRegistered> {
    private String id;

    public User() {
      id = UUID.randomUUID().toString();
      apply(new UserRegistered(id, UUID.randomUUID(), Instant.now(), Map.of()));
    }

    @Override
    public boolean isDeleted() {
      return false;
    }

    @Override
    public String getId() {
      return id;
    }
  }

  public static class UserRegistered implements InternalDomainEvent.ConstructionEvent {
    private String aggregateId;
    private UUID eventId;
    private Instant occurredOn;
    private Map<String, String> metadata;

    public UserRegistered(
        String aggregateId, UUID eventId, Instant occurredOn, Map<String, String> metadata) {
      this.aggregateId = aggregateId;
      this.eventId = eventId;
      this.occurredOn = occurredOn;
      this.metadata = metadata;
    }

    @Override
    public UUID id() {
      return eventId;
    }

    @Override
    public Instant occurredOn() {
      return occurredOn;
    }

    @Override
    public Map<String, String> metadata() {
      return metadata;
    }

    @Override
    public String source() {
      return aggregateId;
    }
  }
}
