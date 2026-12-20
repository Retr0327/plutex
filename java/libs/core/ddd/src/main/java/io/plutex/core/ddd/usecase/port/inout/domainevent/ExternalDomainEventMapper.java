package io.plutex.core.ddd.usecase.port.inout.domainevent;

import io.plutex.core.common.json.Json;
import java.util.List;
import java.util.Objects;

/**
 * {@code ExternalDomainEventMapper} maps (1) an {@link ExternalDomainEvent} to {@link
 * DomainEventData} and (2) a {@code DomainEventData} back to an {@code ExternalDomainEvent}.
 *
 * <p>Producers and consumers use the same mappings from {@link ExternalDomainEventTypeMapper}, so a
 * consumer can resolve the type string carried through the outbox and broker to its event class.
 */
public class ExternalDomainEventMapper {
  private final ExternalDomainEventTypeMapper typeMapper;

  public ExternalDomainEventMapper(ExternalDomainEventTypeMapper typeMapper) {
    this.typeMapper = Objects.requireNonNull(typeMapper);
  }

  public DomainEventData toData(ExternalDomainEvent event) {
    Objects.requireNonNull(event);
    return DomainEventDataBuilder.json(typeMapper.toMappingType(event), event)
        .eventId(event.id())
        .metadataAsJson(event.metadata())
        .build();
  }

  public List<DomainEventData> toData(List<? extends ExternalDomainEvent> events) {
    Objects.requireNonNull(events);
    return events.stream().map(this::toData).toList();
  }

  /** Lets a consumer skip event types it does not know instead of failing on them. */
  public boolean supports(DomainEventData data) {
    return typeMapper.containsMappingType(Objects.requireNonNull(data, "data").eventType());
  }

  public ExternalDomainEvent toDomain(DomainEventData data) {
    Objects.requireNonNull(data);
    return read(data, typeMapper.toClass(data.eventType()));
  }

  public <T extends ExternalDomainEvent> T toDomain(DomainEventData data, Class<T> expectedType) {
    Objects.requireNonNull(data);
    Objects.requireNonNull(expectedType);

    Class<? extends ExternalDomainEvent> eventClass = typeMapper.toClass(data.eventType());
    if (!expectedType.isAssignableFrom(eventClass)) {
      throw new IllegalArgumentException(
          "Event type "
              + data.eventType()
              + " maps to "
              + eventClass.getName()
              + ", expected "
              + expectedType.getName());
    }
    return expectedType.cast(read(data, eventClass));
  }

  public String typeOf(Class<? extends ExternalDomainEvent> eventClass) {
    return typeMapper.toMappingType(eventClass);
  }

  private ExternalDomainEvent read(
      DomainEventData data, Class<? extends ExternalDomainEvent> eventClass) {
    ExternalDomainEvent event;
    try {
      event = Json.readAs(data.payload(), eventClass);
    } catch (RuntimeException e) {
      throw new IllegalArgumentException(
          "Failed to deserialize external event type: " + data.eventType(), e);
    }
    if (Objects.isNull(event)) {
      throw new IllegalArgumentException("Event body resolved to null: " + data.eventType());
    }
    return event;
  }
}
