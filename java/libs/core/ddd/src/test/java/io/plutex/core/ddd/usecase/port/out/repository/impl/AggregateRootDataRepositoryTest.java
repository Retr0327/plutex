package io.plutex.core.ddd.usecase.port.out.repository.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.plutex.core.ddd.model.AggregateRoot;
import io.plutex.core.ddd.model.EntityId;
import io.plutex.core.ddd.model.InternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventDataBuilder;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import io.plutex.core.ddd.usecase.port.out.repository.RepositoryException;
import io.plutex.core.ddd.usecase.port.out.repository.impl.outbox.OutboxData;
import io.plutex.core.ddd.usecase.port.out.repository.impl.outbox.OutboxRepositoryPeer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public class AggregateRootDataRepositoryTest {
  private final InMemoryOutboxRepositoryPeer peer = new InMemoryOutboxRepositoryPeer();
  private final Repository<User, UserId> repository =
      AggregateRootDataRepository.create(peer, new UserMapper());

  @Test
  public void find_a_non_existing_user() {
    assertTrue(repository.findById(new UserId("unknown")).isEmpty());
  }

  @Test
  public void save_and_find_a_user() {
    User user = User.register("user-1", "Bob");
    var registered = user.getLastDomainEvent().orElseThrow();

    repository.save(user);

    assertEquals(0, user.getVersion());
    assertEquals(0, user.getDomainEventSize());
    assertEquals(1, peer.outbox.size());
    assertEquals(registered.id(), peer.outbox.getFirst().id());

    User found = repository.findById(new UserId("user-1")).orElseThrow();
    assertNotSame(user, found);
    assertEquals(user.getId(), found.getId());
    assertEquals("Bob", found.name);
    assertEquals(user.getVersion(), found.getVersion());
    assertEquals(0, found.getDomainEventSize());
  }

  @Test
  public void save_a_user_twice_should_write_the_registration_event_only_once() {
    User user = User.register("user-1", "Bob");

    repository.save(user);
    repository.save(user);

    assertEquals(1, user.getVersion());
    assertEquals(1, peer.outbox.size());
    assertEquals(0, user.getDomainEventSize());
  }

  @Test
  public void save_a_user_should_copy_the_version_assigned_by_the_peer() {
    User user = User.register("user-1", "Bob");
    peer.nextVersion = 7;

    repository.save(user);

    assertEquals(7, user.getVersion());
  }

  @Test
  public void save_and_delete_a_user_without_pending_events() {
    var stateRepository =
        AggregateRootDataRepository.create(new InMemoryRepositoryPeer(), new UserMapper());
    User user = new User(new UserId("user-1"), "Bob", AggregateRoot.NO_VERSION);

    stateRepository.save(user);

    User found = stateRepository.findById(user.getId()).orElseThrow();
    assertEquals("Bob", found.name);
    assertEquals(0, found.getVersion());

    stateRepository.delete(found);
    assertTrue(stateRepository.findById(user.getId()).isEmpty());
  }

  @Test
  public void save_a_user_with_pending_events_without_an_outbox_should_fail() {
    var statePeer = new InMemoryRepositoryPeer();
    var stateRepository = AggregateRootDataRepository.create(statePeer, new UserMapper());
    User user = User.register("user-1", "Bob");
    var registered = user.getLastDomainEvent().orElseThrow();

    assertThrows(RepositoryException.class, () -> stateRepository.save(user));

    assertEquals(0, statePeer.writes);
    assertEquals(AggregateRoot.NO_VERSION, user.getVersion());
    assertEquals(List.of(registered), user.getDomainEvents());
  }

  @Test
  public void save_a_user_should_fail_when_the_mapper_loses_an_event() {
    User user = User.register("user-1", "Bob");
    var registered = user.getLastDomainEvent().orElseThrow();
    var incompleteRepository = repositoryWithMappedEvents();

    assertThrows(RepositoryException.class, () -> incompleteRepository.save(user));

    assertEquals(0, peer.writes);
    assertTrue(peer.outbox.isEmpty());
    assertEquals(AggregateRoot.NO_VERSION, user.getVersion());
    assertEquals(List.of(registered), user.getDomainEvents());
  }

  @Test
  public void save_a_user_should_fail_when_the_mapper_duplicates_an_event() {
    User user = User.register("user-1", "Bob");
    var registered = user.getLastDomainEvent().orElseThrow();
    var data = UserMapper.toEventData(registered);
    var duplicatingRepository = repositoryWithMappedEvents(data, data);

    assertThrows(RepositoryException.class, () -> duplicatingRepository.save(user));

    assertEquals(0, peer.writes);
    assertTrue(peer.outbox.isEmpty());
    assertEquals(List.of(registered), user.getDomainEvents());
  }

  @Test
  public void delete_a_user() {
    User user = User.register("user-1", "Bob");
    repository.save(user);
    user.markAsDeleted();
    var deleted = user.getLastDomainEvent().orElseThrow();

    repository.delete(user);

    assertTrue(repository.findById(user.getId()).isEmpty());
    assertEquals(0, user.getDomainEventSize());
    assertEquals(2, peer.outbox.size());
    assertEquals(deleted.id(), peer.outbox.getLast().id());
  }

  @Test
  public void delete_a_user_with_pending_events_without_an_outbox_should_fail() {
    var statePeer = new InMemoryRepositoryPeer();
    var stateRepository = AggregateRootDataRepository.create(statePeer, new UserMapper());
    User user = new User(new UserId("user-1"), "Bob", AggregateRoot.NO_VERSION);
    stateRepository.save(user);
    user.markAsDeleted();
    var deleted = user.getLastDomainEvent().orElseThrow();

    assertThrows(RepositoryException.class, () -> stateRepository.delete(user));

    assertEquals(1, statePeer.writes);
    assertTrue(stateRepository.findById(user.getId()).isPresent());
    assertEquals(List.of(deleted), user.getDomainEvents());
  }

  @Test
  public void delete_a_user_should_fail_when_the_mapper_loses_the_deletion_event() {
    User user = User.register("user-1", "Bob");
    repository.save(user);
    user.markAsDeleted();
    var deleted = user.getLastDomainEvent().orElseThrow();
    var incompleteRepository = repositoryWithMappedEvents();

    assertThrows(RepositoryException.class, () -> incompleteRepository.delete(user));

    assertEquals(1, peer.writes);
    assertTrue(repository.findById(user.getId()).isPresent());
    assertEquals(1, peer.outbox.size());
    assertEquals(List.of(deleted), user.getDomainEvents());
  }

  @Test
  public void find_a_user_should_translate_the_peer_exception() {
    var failingPeer = new FailingRepositoryPeer();
    var failingRepository = AggregateRootDataRepository.create(failingPeer, new UserMapper());

    var error =
        assertThrows(
            RepositoryException.class, () -> failingRepository.findById(new UserId("user-1")));

    assertSame(failingPeer.failure, error.getCause());
    assertEquals(failingPeer.failure.getMessage(), error.getMessage());
  }

  @Test
  public void a_failed_save_should_preserve_the_version_and_pending_events() {
    var failingPeer = new FailingRepositoryPeer();
    var failingRepository = AggregateRootDataRepository.create(failingPeer, new UserMapper());
    User user = User.register("user-1", "Bob");
    var registered = user.getLastDomainEvent().orElseThrow();

    var error = assertThrows(RepositoryException.class, () -> failingRepository.save(user));

    assertSame(failingPeer.failure, error.getCause());
    assertEquals(failingPeer.failure.getMessage(), error.getMessage());
    assertEquals(AggregateRoot.NO_VERSION, user.getVersion());
    assertEquals(List.of(registered), user.getDomainEvents());
  }

  @Test
  public void a_failed_delete_should_preserve_the_version_and_pending_events() {
    var failingPeer = new FailingRepositoryPeer();
    var failingRepository = AggregateRootDataRepository.create(failingPeer, new UserMapper());
    User user = new User(new UserId("user-1"), "Bob", 3);
    user.markAsDeleted();
    var deleted = user.getLastDomainEvent().orElseThrow();

    var error = assertThrows(RepositoryException.class, () -> failingRepository.delete(user));

    assertSame(failingPeer.failure, error.getCause());
    assertEquals(failingPeer.failure.getMessage(), error.getMessage());
    assertEquals(3, user.getVersion());
    assertEquals(List.of(deleted), user.getDomainEvents());
  }

  private Repository<User, UserId> repositoryWithMappedEvents(DomainEventData... events) {
    var mapper =
        new UserMapper() {
          @Override
          public UserData toData(User user) {
            UserData data = super.toData(user);
            data.setDomainEventDataList(List.of(events));
            return data;
          }
        };
    return AggregateRootDataRepository.create(peer, mapper);
  }

  private record UserId(String value) implements EntityId<String> {
    @Override
    public String value() {
      return value;
    }
  }

  private record UserRegistered(
      UUID id, String source, Instant occurredOn, Map<String, String> metadata)
      implements InternalDomainEvent.ConstructionEvent {}

  private record UserDeleted(
      UUID id, String source, Instant occurredOn, Map<String, String> metadata)
      implements InternalDomainEvent.DestructionEvent {}

  private static class User extends AggregateRoot<UserId, InternalDomainEvent> {
    private final UserId id;
    private final String name;

    User(UserId id, String name, long version) {
      this.id = id;
      this.name = name;
      setVersion(version);
    }

    static User register(String id, String name) {
      User user = new User(new UserId(id), name, NO_VERSION);
      user.apply(new UserRegistered(UUID.randomUUID(), id, Instant.EPOCH, Map.of()));
      return user;
    }

    void markAsDeleted() {
      isDeleted = true;
      apply(new UserDeleted(UUID.randomUUID(), id.value(), Instant.EPOCH, Map.of()));
    }

    @Override
    public UserId getId() {
      return id;
    }
  }

  private static class UserData extends OutboxData<String>
      implements VersionedAggregateRootData<String> {
    private final String id;
    private final String name;
    private long version;

    UserData(String id, String name, long version) {
      this.id = id;
      this.name = name;
      this.version = version;
    }

    @Override
    public String getId() {
      return id;
    }

    @Override
    public long getVersion() {
      return version;
    }

    @Override
    public UserData setVersion(long version) {
      this.version = version;
      return this;
    }
  }

  private static class UserMapper implements AggregateRootDataMapper<User, UserData> {
    @Override
    public User toDomain(UserData data) {
      return new User(new UserId(data.getId()), data.name, data.getVersion());
    }

    @Override
    public UserData toData(User user) {
      var data = new UserData(user.getId().value(), user.name, user.getVersion());
      data.setDomainEventDataList(
          user.getDomainEvents().stream().map(UserMapper::toEventData).toList());
      return data;
    }

    static DomainEventData toEventData(InternalDomainEvent event) {
      return DomainEventDataBuilder.json(event.getClass().getSimpleName(), event)
          .eventId(event.id())
          .build();
    }
  }

  private static class InMemoryRepositoryPeer implements RepositoryPeer<UserData, String> {
    private final Map<String, UserData> rows = new HashMap<>();
    long nextVersion;
    int writes;

    @Override
    public Optional<UserData> findById(String id) {
      return Optional.ofNullable(rows.get(id));
    }

    @Override
    public void save(UserData data) {
      writes++;
      data.setVersion(nextVersion++);
      rows.put(data.getId(), data);
    }

    @Override
    public void delete(UserData data) {
      writes++;
      rows.remove(data.getId());
    }
  }

  private static class InMemoryOutboxRepositoryPeer extends InMemoryRepositoryPeer
      implements OutboxRepositoryPeer<UserData, String> {
    final List<DomainEventData> outbox = new ArrayList<>();

    @Override
    public void save(UserData data) {
      super.save(data);
      outbox.addAll(data.getDomainEventDataList());
    }

    @Override
    public void delete(UserData data) {
      super.delete(data);
      outbox.addAll(data.getDomainEventDataList());
    }
  }

  private static class FailingRepositoryPeer implements OutboxRepositoryPeer<UserData, String> {
    final RepositoryPeerException failure = new RepositoryPeerException("Storage unavailable");

    @Override
    public Optional<UserData> findById(String id) {
      throw failure;
    }

    @Override
    public void save(UserData data) {
      data.setVersion(7);
      throw failure;
    }

    @Override
    public void delete(UserData data) {
      throw failure;
    }
  }
}
