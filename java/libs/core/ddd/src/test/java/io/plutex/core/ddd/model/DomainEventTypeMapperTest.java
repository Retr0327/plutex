package io.plutex.core.ddd.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public class DomainEventTypeMapperTest {
  @Test
  public void toMappingType_returnsTypeForRegisteredClass() {
    var defaultMapper = DomainEventTypeMapper.create();
    defaultMapper.put("UserRegistered", UserRegistered.class);
    defaultMapper.put("UserRenamed", UserRenamed.class);
    assertEquals("UserRegistered", defaultMapper.toMappingType(UserRegistered.class));
  }

  @Test
  public void toMappingType_throwsForUnregisteredClass() {
    var defaultMapper = DomainEventTypeMapper.create();
    defaultMapper.put("UserRenamed", UserRenamed.class);
    assertThrows(RuntimeException.class, () -> defaultMapper.toMappingType(UserRegistered.class));
  }

  @Test
  public void toMappingType_returnsTypeForInstanceOfRegisteredClass() {
    var defaultMapper = DomainEventTypeMapper.create();
    defaultMapper.put("UserRegistered", UserRegistered.class);
    defaultMapper.put("UserRenamed", UserRenamed.class);
    assertEquals(
        "UserRegistered",
        defaultMapper.toMappingType(
            new UserRegistered(
                UUID.randomUUID().toString(), UUID.randomUUID(), Instant.now(), Map.of())));
  }

  @Test
  public void toMappingType_throwsForInstanceOfUnregisteredClass() {
    var defaultMapper = DomainEventTypeMapper.create();
    defaultMapper.put("UserRenamed", UserRenamed.class);
    assertThrows(
        RuntimeException.class,
        () ->
            defaultMapper.toMappingType(
                new UserRegistered(
                    UUID.randomUUID().toString(), UUID.randomUUID(), Instant.now(), Map.of())));
  }

  @Test
  public void containsMappingType_returnsTrueForRegisteredType() {
    var defaultMapper = DomainEventTypeMapper.create();
    defaultMapper.put("UserRegistered", UserRegistered.class);
    defaultMapper.put("UserRenamed", UserRenamed.class);
    assertTrue(defaultMapper.containsMappingType("UserRegistered"));
  }

  @Test
  public void toClass_returnsEventClassForRegisteredType() {
    var defaultMapper = DomainEventTypeMapper.create();
    defaultMapper.put("UserRegistered", UserRegistered.class);
    defaultMapper.put("UserRenamed", UserRenamed.class);
    assertEquals(UserRegistered.class, defaultMapper.toClass("UserRegistered"));
  }

  @Test
  public void toClass_throwsForUnregisteredType() {
    var defaultMapper = DomainEventTypeMapper.create();
    defaultMapper.put("UserRenamed", UserRenamed.class);
    assertThrows(RuntimeException.class, () -> defaultMapper.toClass("UserRegistered"));
  }

  public static class UserRegistered implements InternalDomainEvent {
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

  public static class UserRenamed implements InternalDomainEvent {
    private String aggregateId;
    private String name;
    private UUID eventId;
    private Instant occurredOn;
    private Map<String, String> metadata;

    public UserRenamed(
        String aggregateId,
        String name,
        UUID eventId,
        Instant occurredOn,
        Map<String, String> metadata) {
      this.aggregateId = aggregateId;
      this.name = name;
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

    public String name() {
      return name;
    }
  }
}
