package io.plutex.core.ddd.usecase.port.inout.domainevent;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * {@code ExternalDomainEventTypeMapper} maps (1) an external domain event class to the type string
 * a producer publishes with the event and (2) that string back to the event class a consumer uses
 * to read the payload. Renaming a type string breaks consumers that rely on its old value.
 *
 * <p>Producers and consumers register mappings at startup and use the mapper only for lookups
 * afterwards. Writes are unsynchronized.
 */
public final class ExternalDomainEventTypeMapper {
  private final Map<String, Class<? extends ExternalDomainEvent>> classesByType = new HashMap<>();
  private final Map<Class<? extends ExternalDomainEvent>, String> typesByClass = new HashMap<>();

  private ExternalDomainEventTypeMapper() {}

  public static ExternalDomainEventTypeMapper create() {
    return new ExternalDomainEventTypeMapper();
  }

  public void put(String mappingType, Class<? extends ExternalDomainEvent> eventClass) {
    Objects.requireNonNull(mappingType);
    Objects.requireNonNull(eventClass);

    if (classesByType.containsKey(mappingType)) {
      throw new IllegalArgumentException("Duplicate external event mapping type: " + mappingType);
    }
    if (typesByClass.containsKey(eventClass)) {
      throw new IllegalArgumentException(
          "Each external event class must have exactly one mapping type: " + eventClass.getName());
    }

    classesByType.put(mappingType, eventClass);
    typesByClass.put(eventClass, mappingType);
  }

  public String toMappingType(Class<? extends ExternalDomainEvent> eventClass) {
    String mappingType = typesByClass.get(Objects.requireNonNull(eventClass));
    if (Objects.isNull(mappingType)) {
      throw new IllegalArgumentException(
          "Unsupported external event class: " + eventClass.getName());
    }
    return mappingType;
  }

  public String toMappingType(ExternalDomainEvent event) {
    return toMappingType(Objects.requireNonNull(event).getClass());
  }

  public Class<? extends ExternalDomainEvent> toClass(String mappingType) {
    Class<? extends ExternalDomainEvent> eventClass =
        classesByType.get(Objects.requireNonNull(mappingType));
    if (Objects.isNull(eventClass)) {
      throw new IllegalArgumentException("Unsupported external event mapping type: " + mappingType);
    }
    return eventClass;
  }

  public boolean containsMappingType(String mappingType) {
    return classesByType.containsKey(Objects.requireNonNull(mappingType, "mappingType"));
  }

  public Map<String, Class<? extends ExternalDomainEvent>> getMap() {
    return Collections.unmodifiableMap(classesByType);
  }
}
