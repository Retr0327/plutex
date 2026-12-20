package io.plutex.core.ddd.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * {@code DomainEventTypeMapper} is a class to (1) map a domain event to a constant string to
 * represent its type when storing it in a database; (2) map a string to a domain event class type
 * when an event is from a database.
 *
 * <p>Each bounded context builds its own instance at startup and only reads from it afterwards.
 * Writes are not synchronized.
 */
public final class DomainEventTypeMapper {
  private final Map<String, Class<? extends InternalDomainEvent>> classesByType = new HashMap<>();
  private final Map<Class<? extends InternalDomainEvent>, String> typesByClass = new HashMap<>();

  private DomainEventTypeMapper() {}

  public static DomainEventTypeMapper create() {
    return new DomainEventTypeMapper();
  }

  public void put(String mappingType, Class<? extends InternalDomainEvent> eventClass) {
    Objects.requireNonNull(mappingType);
    Objects.requireNonNull(eventClass);

    if (classesByType.containsKey(mappingType)) {
      throw new IllegalArgumentException("Duplicate event mapping type: " + mappingType);
    }
    if (typesByClass.containsKey(eventClass)) {
      throw new IllegalArgumentException(
          "Each event class must have exactly one mapping type: " + eventClass.getName());
    }

    classesByType.put(mappingType, eventClass);
    typesByClass.put(eventClass, mappingType);
  }

  public String toMappingType(Class<? extends InternalDomainEvent> eventClass) {
    String mappingType = typesByClass.get(Objects.requireNonNull(eventClass));
    if (Objects.isNull(mappingType)) {
      throw new IllegalArgumentException("Unsupported event class: " + eventClass.getName());
    }
    return mappingType;
  }

  public String toMappingType(InternalDomainEvent event) {
    return toMappingType(Objects.requireNonNull(event, "event").getClass());
  }

  public Class<? extends InternalDomainEvent> toClass(String mappingType) {
    Class<? extends InternalDomainEvent> eventClass =
        classesByType.get(Objects.requireNonNull(mappingType));
    if (Objects.isNull(eventClass)) {
      throw new IllegalArgumentException("Unsupported event mapping type: " + mappingType);
    }
    return eventClass;
  }

  public boolean containsMappingType(String mappingType) {
    return classesByType.containsKey(Objects.requireNonNull(mappingType));
  }

  public Map<String, Class<? extends InternalDomainEvent>> getMap() {
    return Collections.unmodifiableMap(classesByType);
  }
}
