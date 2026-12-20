package io.plutex.core.ddd.usecase.port.inout.domainevent;

import io.plutex.core.common.json.Json;
import io.plutex.core.ddd.model.DomainEventTypeMapper;
import io.plutex.core.ddd.model.InternalDomainEvent;
import java.util.List;
import java.util.Objects;

/**
 * {@code DomainEventMapper} is a class to (1) map a {@link io.plutex.core.ddd.model.DomainEvent
 * DomainEvent} to {@code DomainEventData}; (2) map a {@code DomainEventData} to {@link
 * io.plutex.core.ddd.model.DomainEvent DomainEvent}.
 *
 * <p>Each bounded context creates one instance from its own {@link DomainEventTypeMapper}, so it
 * only knows the event types of that bounded context.
 */
public class DomainEventMapper {
  private final DomainEventTypeMapper typeMapper;

  public DomainEventMapper(DomainEventTypeMapper typeMapper) {
    this.typeMapper = Objects.requireNonNull(typeMapper);
  }

  public DomainEventData toData(InternalDomainEvent event) {
    Objects.requireNonNull(event);
    return DomainEventDataBuilder.json(typeMapper.toMappingType(event), event)
        .eventId(event.id())
        .metadataAsJson(event.metadata())
        .build();
  }

  public List<DomainEventData> toData(List<? extends InternalDomainEvent> events) {
    Objects.requireNonNull(events);
    return events.stream().map(this::toData).toList();
  }

  public InternalDomainEvent toDomain(DomainEventData data) {
    Objects.requireNonNull(data, "data");
    return read(data, typeMapper.toClass(data.eventType()));
  }

  public <T extends InternalDomainEvent> T toDomain(DomainEventData data, Class<T> expectedType) {
    Objects.requireNonNull(data);
    Objects.requireNonNull(expectedType);

    Class<? extends InternalDomainEvent> eventClass = typeMapper.toClass(data.eventType());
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

  public List<InternalDomainEvent> toDomain(List<DomainEventData> dataList) {
    Objects.requireNonNull(dataList);
    return dataList.stream().map(this::toDomain).toList();
  }

  private InternalDomainEvent read(
      DomainEventData data, Class<? extends InternalDomainEvent> eventClass) {
    InternalDomainEvent event;
    try {
      event = Json.readAs(data.payload(), eventClass);
    } catch (RuntimeException e) {
      throw new IllegalArgumentException(
          "Failed to deserialize event type: " + data.eventType(), e);
    }
    if (Objects.isNull(event)) {
      throw new IllegalArgumentException("Event body resolved to null: " + data.eventType());
    }
    return event;
  }

  public String typeOf(Class<? extends InternalDomainEvent> eventClass) {
    return typeMapper.toMappingType(eventClass);
  }
}
