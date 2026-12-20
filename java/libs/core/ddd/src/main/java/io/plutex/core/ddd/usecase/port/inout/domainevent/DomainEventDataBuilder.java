package io.plutex.core.ddd.usecase.port.inout.domainevent;

import io.plutex.core.common.json.Json;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

/**
 * {@code DomainEventDataBuilder} is a builder for building {@code DomainEventData} from {@link
 * io.plutex.core.ddd.model.DomainEvent DomainEvent}.
 */
public final class DomainEventDataBuilder {
  private final String eventType;
  private final String contentType;
  private final byte[] payload;

  private UUID id;
  private byte[] metadata;

  private DomainEventDataBuilder(String eventType, String contentType, byte[] payload) {
    this.eventType = eventType;
    this.contentType = contentType;
    this.payload = payload;
  }

  public static DomainEventDataBuilder json(String eventType, Object payload) {
    return new DomainEventDataBuilder(eventType, "application/json", Json.asBytes(payload));
  }

  public static DomainEventDataBuilder binary(String eventType, byte[] payload) {
    return new DomainEventDataBuilder(eventType, "application/octet-stream", payload);
  }

  public DomainEventDataBuilder eventId(UUID id) {
    this.id = id;
    return this;
  }

  public DomainEventDataBuilder metadataAsJson(Object value) {
    return metadataAsBytes(Json.asBytes(value));
  }

  public DomainEventDataBuilder metadataAsBytes(byte[] value) {
    this.metadata = value;
    return this;
  }

  public DomainEventData build() {
    return new DomainEventData(
        Objects.isNull(id) ? UUID.randomUUID() : id,
        eventType,
        contentType,
        payload,
        Objects.isNull(metadata) ? "{}".getBytes(StandardCharsets.UTF_8) : metadata);
  }
}
