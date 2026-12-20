package io.plutex.core.common.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.core.exc.StreamReadException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

public class JsonTest {
  @Test
  public void asBytes_shouldWriteNameAndTimestampAsText() {
    var sample = new Sample("example", Instant.parse("2024-01-01T00:00:00Z"));

    var json = Json.readTree(Json.asBytes(sample));

    assertEquals("example", json.at("/name").stringValue());
    assertEquals("2024-01-01T00:00:00Z", json.at("/timestamp").stringValue());
  }

  @Test
  public void readAs_shouldDeserializeNameAndTimestamp() {
    String json =
        """
        {"name":"example","timestamp":"2024-01-01T00:00:00Z"}
        """;

    var sample = Json.readAs(json.getBytes(StandardCharsets.UTF_8), Sample.class);

    assertEquals("example", sample.name());
    assertEquals(Instant.parse("2024-01-01T00:00:00Z"), sample.timestamp());
  }

  @Test
  public void readAs_shouldPreserveListElementTypeAndOrder() {
    String json =
        """
        [{"value":3},{"value":5}]
        """;

    var values =
        Json.readAs(json.getBytes(StandardCharsets.UTF_8), new TypeReference<List<IntValue>>() {});

    assertEquals(List.of(new IntValue(3), new IntValue(5)), values);
  }

  @Test
  public void readValue_shouldAcceptUnquotedFieldNames() {
    var result = Json.readValue("{value:3}", IntValue.class);

    assertEquals(new IntValue(3), result);
  }

  @Test
  public void readValue_shouldPreserveUntypedDecimalPrecision() {
    String json =
        """
        {"value":0.10000000000000001}
        """;

    Map<?, ?> result = Json.readValue(json, Map.class);

    assertEquals(new BigDecimal("0.10000000000000001"), result.get("value"));
  }

  @Test
  public void readValue_shouldRejectFractionalValueForInt() {
    assertThrows(
        InvalidFormatException.class, () -> Json.readValue("{\"value\":1.5}", IntValue.class));
  }

  @Test
  public void readValue_shouldRejectNullForPrimitiveInt() {
    assertThrows(
        MismatchedInputException.class, () -> Json.readValue("{\"value\":null}", IntValue.class));
  }

  @Test
  public void readValue_shouldRejectUnknownProperty() {
    assertThrows(
        UnrecognizedPropertyException.class,
        () -> Json.readValue("{\"value\":3,\"extra\":0}", IntValue.class));
  }

  @Test
  public void readValue_shouldRejectInvalidJson() {
    assertThrows(StreamReadException.class, () -> Json.readValue("bad json", IntValue.class));
  }

  @Test
  public void asString_shouldWritePrivateFieldsAndIgnoreGetters() {
    var json = Json.readTree(Json.asString(new SampleWithGetters()));

    assertEquals("example", json.at("/name").stringValue());
    assertFalse(json.has("displayName"));
    assertFalse(json.has("enabled"));
  }

  record Sample(String name, Instant timestamp) {}

  record IntValue(int value) {}

  static class SampleWithGetters {
    private final String name = "example";

    public String getDisplayName() {
      return "Display: " + name;
    }

    public boolean isEnabled() {
      return false;
    }
  }
}
