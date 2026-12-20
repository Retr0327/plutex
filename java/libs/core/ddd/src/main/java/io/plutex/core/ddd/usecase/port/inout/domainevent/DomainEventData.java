package io.plutex.core.ddd.usecase.port.inout.domainevent;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * {@code DomainEventData} is a persistent object for storing domain events to database or reading
 * from database.
 */
public record DomainEventData(
    UUID id, String eventType, String contentType, byte[] payload, byte[] metadata) {

  public DomainEventData {
    Objects.requireNonNull(id);
    Objects.requireNonNull(eventType);
    Objects.requireNonNull(contentType);
    Objects.requireNonNull(payload);
    Objects.requireNonNull(metadata);
  }

  @Override
  public boolean equals(Object other) {
    return this == other
        || (other instanceof DomainEventData that
            && id.equals(that.id)
            && eventType.equals(that.eventType)
            && contentType.equals(that.contentType)
            && contentEquals(payload, that.payload)
            && contentEquals(metadata, that.metadata));
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, eventType, contentType);
  }

  private static boolean contentEquals(byte[] left, byte[] right) {
    if (Arrays.equals(left, right)) {
      return true;
    }
    try {
      String source = new String(left, StandardCharsets.UTF_8);
      JSONObject other = new JSONObject(new String(right, StandardCharsets.UTF_8));
      return new JSONObject(source).similar(other);
    } catch (JSONException e) {
      return false;
    }
  }
}
