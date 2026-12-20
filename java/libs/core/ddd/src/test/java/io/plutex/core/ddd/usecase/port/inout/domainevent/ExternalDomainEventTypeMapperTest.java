package io.plutex.core.ddd.usecase.port.inout.domainevent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ExternalDomainEventTypeMapperTest {
  private static final String REGISTERED_TYPE = "external.user.UserRegistered";
  private static final String RENAMED_TYPE = "external.user.UserRenamed";
  private static final UserRegistered EVENT =
      new UserRegistered("user-1", new UUID(0, 1), Instant.EPOCH, Map.of());

  private final ExternalDomainEventTypeMapper mapper = ExternalDomainEventTypeMapper.create();

  @Test
  void toMappingType_returnsTypeForRegisteredClass() {
    registerBothEvents();
    assertEquals(REGISTERED_TYPE, mapper.toMappingType(UserRegistered.class));
  }

  @Test
  void toMappingType_throwsForUnregisteredClass() {
    mapper.put(RENAMED_TYPE, UserRenamed.class);
    assertThrows(IllegalArgumentException.class, () -> mapper.toMappingType(UserRegistered.class));
  }

  @Test
  void toMappingType_returnsTypeForInstanceOfRegisteredClass() {
    registerBothEvents();
    assertEquals(REGISTERED_TYPE, mapper.toMappingType(EVENT));
  }

  @Test
  void toMappingType_throwsForInstanceOfUnregisteredClass() {
    mapper.put(RENAMED_TYPE, UserRenamed.class);
    assertThrows(IllegalArgumentException.class, () -> mapper.toMappingType(EVENT));
  }

  @Test
  void containsMappingType_returnsTrueForRegisteredType() {
    registerBothEvents();
    assertTrue(mapper.containsMappingType(REGISTERED_TYPE));
  }

  @Test
  void toClass_returnsEventClassForRegisteredType() {
    registerBothEvents();
    assertEquals(UserRegistered.class, mapper.toClass(REGISTERED_TYPE));
  }

  @Test
  void toClass_throwsForUnregisteredType() {
    mapper.put(RENAMED_TYPE, UserRenamed.class);
    assertThrows(IllegalArgumentException.class, () -> mapper.toClass(REGISTERED_TYPE));
  }

  private void registerBothEvents() {
    mapper.put(REGISTERED_TYPE, UserRegistered.class);
    mapper.put(RENAMED_TYPE, UserRenamed.class);
  }

  private record UserRegistered(
      String source, UUID id, Instant occurredOn, Map<String, String> metadata)
      implements ExternalDomainEvent {}

  private record UserRenamed(
      String source, String name, UUID id, Instant occurredOn, Map<String, String> metadata)
      implements ExternalDomainEvent {}
}
