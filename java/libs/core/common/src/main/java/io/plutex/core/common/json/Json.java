package io.plutex.core.common.json;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import tools.jackson.core.json.JsonReadFeature;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

/** {@code Json} is a Json mapper supporting conversion of domain events. */
public final class Json {
  private static final JsonMapper mapper =
      JsonMapper.builder()
          .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
          .enable(JsonReadFeature.ALLOW_UNQUOTED_PROPERTY_NAMES)
          .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
          .changeDefaultVisibility(
              visibility ->
                  visibility
                      .withFieldVisibility(JsonAutoDetect.Visibility.ANY)
                      .withGetterVisibility(JsonAutoDetect.Visibility.NONE)
                      .withIsGetterVisibility(JsonAutoDetect.Visibility.NONE))
          .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
          .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
          .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
          .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
          .build();

  private Json() {}

  public static String asString(Object value) {
    return mapper.writeValueAsString(value);
  }

  public static byte[] asBytes(Object value) {
    return mapper.writeValueAsBytes(value);
  }

  public static <T> T readValue(String content, Class<T> valueType) {
    return mapper.readValue(content, valueType);
  }

  public static <T> T readAs(byte[] content, Class<T> valueType) {
    return mapper.readValue(content, valueType);
  }

  public static <T> T readAs(byte[] content, TypeReference<T> valueType) {
    return mapper.readValue(content, valueType);
  }

  public static JsonNode readTree(String content) {
    return mapper.readTree(content);
  }

  public static JsonNode readTree(byte[] content) {
    return mapper.readTree(content);
  }
}
