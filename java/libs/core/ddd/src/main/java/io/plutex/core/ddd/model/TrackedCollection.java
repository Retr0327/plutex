package io.plutex.core.ddd.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * {@code TrackedCollection} tracks the current items in a domain collection and the items that were
 * added, removed, or modified since it was restored.
 *
 * <p>Items must have a stable identity. The first access checks initial items for duplicate
 * identities. Call {@link #update} to register in-place changes to a mutable item. Snapshots copy
 * the lists and retain references to their elements.
 *
 * @param <T> the type parameter for collection item
 */
public abstract class TrackedCollection<T> {
  private final TrackedCollectionView<T> readOnlyView = new ReadOnlyView();
  private State state;

  protected TrackedCollection() {
    this(List.of());
  }

  protected TrackedCollection(Collection<T> initial) {
    state = new State(initial);
  }

  protected abstract boolean isSameItem(T left, T right);

  public final TrackedCollectionView<T> asReadOnly() {
    state.validateInitial();
    return readOnlyView;
  }

  public List<T> getItems() {
    state.validateInitial();
    return List.copyOf(state.current);
  }

  public List<T> getNewItems() {
    state.validateInitial();
    return List.copyOf(state.newItems);
  }

  public List<T> getRemovedItems() {
    state.validateInitial();
    return List.copyOf(state.removedItems);
  }

  public List<T> getModifiedItems() {
    state.validateInitial();
    if (state.modifiedItems.size() <= 1) {
      return List.copyOf(state.modifiedItems);
    }
    if (state.modifiedItems.size() == state.current.size()) {
      return List.copyOf(state.current);
    }
    return state.current.stream()
        .filter(item -> state.indexOf(state.modifiedItems, item) >= 0)
        .toList();
  }

  protected int getSize() {
    state.validateInitial();
    return state.current.size();
  }

  public boolean exists(T item) {
    return state.currentIndex(item) >= 0;
  }

  public Optional<T> find(Predicate<? super T> predicate) {
    state.validateInitial();
    Objects.requireNonNull(predicate);
    return state.current.stream().filter(predicate).findFirst();
  }

  public void clear() {
    state.validateInitial();
    new ArrayList<>(state.current).forEach(this::remove);
  }

  public boolean hasChanges() {
    state.validateInitial();
    return !state.newItems.isEmpty()
        || !state.removedItems.isEmpty()
        || !state.modifiedItems.isEmpty();
  }

  public void add(T item) {
    if (state.currentIndex(item) >= 0) {
      return;
    }

    if (state.removeFrom(state.removedItems, item)) {
      state.modifiedItems.add(item);
    } else {
      state.newItems.add(item);
    }
    state.current.add(item);
  }

  public void remove(T item) {
    int index = state.currentIndex(item);
    if (index < 0) {
      return;
    }

    T removed = state.current.remove(index);
    if (state.removeFrom(state.newItems, removed)) {
      return;
    }
    state.removeFrom(state.modifiedItems, removed);
    state.removedItems.add(removed);
  }

  public boolean update(T item) {
    int index = state.currentIndex(item);
    if (index < 0) {
      return false;
    }

    state.current.set(index, item);
    int newIndex = state.indexOf(state.newItems, item);
    if (newIndex >= 0) {
      state.newItems.set(newIndex, item);
      return true;
    }

    int modifiedIndex = state.indexOf(state.modifiedItems, item);
    if (modifiedIndex < 0) {
      state.modifiedItems.add(item);
    } else {
      state.modifiedItems.set(modifiedIndex, item);
    }
    return true;
  }

  public Snapshot<T> createSnapshot() {
    return new Snapshot<>(
        state.current, state.initial, state.newItems, state.removedItems, getModifiedItems());
  }

  public void restoreSnapshot(Snapshot<T> snapshot) {
    state = new State(Objects.requireNonNull(snapshot));
  }

  private final class State {
    final List<T> initial;
    final List<T> current;
    final List<T> newItems = new ArrayList<>();
    final List<T> removedItems;
    final List<T> modifiedItems = new ArrayList<>();
    boolean needsInitialValidation;

    State(Collection<T> source) {
      initial = Objects.isNull(source) ? List.of() : List.copyOf(source);
      current = initial.isEmpty() ? new ArrayList<>() : new ArrayList<>(initial);
      removedItems = new ArrayList<>();
      needsInitialValidation = initial.size() > 1;
    }

    State(Snapshot<T> snapshot) {
      initial = snapshot.initial();
      current = new ArrayList<>(snapshot.current());
      requireUnique(initial);
      requireUnique(current);

      var missing = new ArrayList<>(initial);
      for (T item : current) {
        if (!removeFrom(missing, item)) {
          newItems.add(item);
        } else if (indexOf(snapshot.modifiedItems(), item) >= 0) {
          modifiedItems.add(item);
        }
      }
      requireSameIdentities(newItems, snapshot.newItems(), "newItems");
      requireSameIdentities(missing, snapshot.removedItems(), "removedItems");
      requireSameIdentities(modifiedItems, snapshot.modifiedItems(), "modifiedItems");
      removedItems = new ArrayList<>(snapshot.removedItems());
    }

    void validateInitial() {
      if (needsInitialValidation) {
        requireUnique(initial);
        needsInitialValidation = false;
      }
    }

    int currentIndex(T item) {
      validateInitial();
      return indexOf(current, Objects.requireNonNull(item, "item"));
    }

    int indexOf(List<T> items, T item) {
      for (int i = 0; i < items.size(); i++) {
        if (isSameItem(items.get(i), item)) {
          return i;
        }
      }
      return -1;
    }

    boolean removeFrom(List<T> items, T item) {
      int index = indexOf(items, item);
      if (index < 0) {
        return false;
      }
      items.remove(index);
      return true;
    }

    void requireUnique(List<T> items) {
      for (int i = 1; i < items.size(); i++) {
        if (indexOf(items, items.get(i)) != i) {
          throw new IllegalArgumentException("Duplicate item identity");
        }
      }
    }

    void requireSameIdentities(List<T> expected, List<T> actual, String name) {
      if (expected.size() != actual.size()
          || expected.stream().anyMatch(item -> indexOf(actual, item) < 0)) {
        throw new IllegalArgumentException("Inconsistent snapshot " + name);
      }
    }
  }

  public interface TrackedCollectionView<T> {
    List<T> getItems();

    List<T> getNewItems();

    List<T> getModifiedItems();

    List<T> getRemovedItems();

    boolean hasChanges();
  }

  private final class ReadOnlyView implements TrackedCollectionView<T> {
    @Override
    public List<T> getItems() {
      return TrackedCollection.this.getItems();
    }

    @Override
    public List<T> getNewItems() {
      return TrackedCollection.this.getNewItems();
    }

    @Override
    public List<T> getModifiedItems() {
      return TrackedCollection.this.getModifiedItems();
    }

    @Override
    public List<T> getRemovedItems() {
      return TrackedCollection.this.getRemovedItems();
    }

    @Override
    public boolean hasChanges() {
      return TrackedCollection.this.hasChanges();
    }
  }

  public record Snapshot<T>(
      List<T> current,
      List<T> initial,
      List<T> newItems,
      List<T> removedItems,
      List<T> modifiedItems) {
    public Snapshot {
      current = List.copyOf(current);
      initial = List.copyOf(initial);
      newItems = List.copyOf(newItems);
      removedItems = List.copyOf(removedItems);
      modifiedItems = List.copyOf(modifiedItems);
    }
  }
}
