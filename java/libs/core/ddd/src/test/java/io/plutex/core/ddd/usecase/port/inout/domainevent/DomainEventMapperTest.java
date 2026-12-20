package io.plutex.core.ddd.usecase.port.inout.domainevent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.plutex.core.ddd.model.DomainEventTypeMapper;
import io.plutex.core.ddd.model.InternalDomainEvent;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class DomainEventMapperTest {
  private DomainEventTypeMapper typeMapper;
  private DomainEventMapper mapper;

  @BeforeEach
  public void setUp() {
    typeMapper = DomainEventTypeMapper.create();
    typeMapper.put("TestEvent", TestEvent.class);
    typeMapper.put("AnotherTestEvent", AnotherTestEvent.class);
    mapper = new DomainEventMapper(typeMapper);
  }

  @Test
  public void toDomain_shouldDeserializeCorrectly() {
    UUID eventId = UUID.randomUUID();
    String eventBody =
        "{\"id\":\"" + eventId + "\",\"name\":\"Test\",\"occurredOn\":\"2024-01-01T00:00:00Z\"}";
    DomainEventData data =
        new DomainEventData(
            UUID.randomUUID(),
            "TestEvent",
            "application/json",
            eventBody.getBytes(),
            "{}".getBytes());

    TestEvent result = mapper.toDomain(data, TestEvent.class);

    assertNotNull(result);
    assertEquals(eventId, result.id());
    assertEquals("Test", result.name);
  }

  @Test
  public void toDomain_shouldThrowExceptionForUnknownEventType() {
    DomainEventData data =
        new DomainEventData(
            UUID.randomUUID(),
            "UnknownEvent",
            "application/json",
            "{}".getBytes(),
            "{}".getBytes());

    RuntimeException exception = assertThrows(RuntimeException.class, () -> mapper.toDomain(data));
    assertTrue(exception.getMessage().contains("UnknownEvent"));
  }

  @Test
  public void constructor_shouldThrowExceptionWhenMapperNotSet() {
    Exception exception =
        assertThrows(NullPointerException.class, () -> new DomainEventMapper(null));
    assertTrue(exception.getMessage().contains("typeMapper"));
  }

  record TestEvent(
      UUID id, String name, Instant occurredOn, String aggregateId, Map<String, String> metadata)
      implements InternalDomainEvent {
    @Override
    public String source() {
      return aggregateId;
    }
  }

  record AnotherTestEvent(
      UUID id, String name, Instant occurredOn, String aggregateId, Map<String, String> metadata)
      implements InternalDomainEvent {
    @Override
    public Instant occurredOn() {
      return Instant.now();
    }

    @Override
    public String source() {
      return aggregateId;
    }
  }
}
