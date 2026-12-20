package io.plutex.core.ddd.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * {@code TrackedCollection} tracks the current items in a domain collection and the items that were
 * added, removed, or modified since it was restored.
 *
 * @param <T> the type parameter for collection item
 */
public abstract class TrackedCollection<T> {
  private final TrackedCollectionView<T> readOnlyView = new ReadOnlyView();
  private List<T> current;
  private List<T> initial;
  private List<T> newItems;
  private List<T> removedItems;
  private List<T> modifiedItems;

  protected TrackedCollection() {
    current = new ArrayList<>();
    initial = new ArrayList<>();
    newItems = new ArrayList<>();
    removedItems = new ArrayList<>();
    modifiedItems = new ArrayList<>();
  }

  protected TrackedCollection(java.util.Collection<T> initial) {
    this();
    if (Objects.nonNull(initial)) {
      this.current = new ArrayList<>(initial);
      this.initial = new ArrayList<>(initial);
    }
  }

  protected abstract boolean isSameItem(T left, T right);

  public final TrackedCollectionView<T> asReadOnly() {
    return readOnlyView;
  }

  public List<T> getItems() {
    return copyOf(current);
  }

  public List<T> getNewItems() {
    return copyOf(newItems);
  }

  public List<T> getRemovedItems() {
    return copyOf(removedItems);
  }

  public List<T> getModifiedItems() {
    List<T> currentModifiedItems = new ArrayList<>();
    for (T item : current) {
      if (isModified(item)) {
        currentModifiedItems.add(item);
      }
    }
    return Collections.unmodifiableList(currentModifiedItems);
  }

  protected int getSize() {
    return current.size();
  }

  public boolean exists(T item) {
    return isCurrent(item);
  }

  public Optional<T> find(Predicate<? super T> predicate) {
    Objects.requireNonNull(predicate);
    return current.stream().filter(predicate).findFirst();
  }

  public void clear() {
    new ArrayList<>(current).forEach(this::remove);
  }

  public boolean hasChanges() {
    return !newItems.isEmpty() || !removedItems.isEmpty() || !modifiedItems.isEmpty();
  }

  public void add(T item) {
    if (isCurrent(item)) {
      return;
    }
    if (isRemoved(item)) {
      removeFrom(removedItems, item);
    }
    int modifiedIndex = indexOf(modifiedItems, item);
    if (modifiedIndex != -1) {
      modifiedItems.set(modifiedIndex, item);
    }
    if (!isNew(item) && !isInitial(item)) {
      newItems.add(item);
    }
    current.add(item);
  }

  public void remove(T item) {
    int currentIndex = indexOf(current, item);
    if (currentIndex == -1) {
      return;
    }

    T removedItem = current.get(currentIndex);
    removeFrom(current, removedItem);
    if (isNew(removedItem)) {
      removeFrom(newItems, removedItem);
      return;
    }
    if (!isRemoved(removedItem)) {
      removedItems.add(removedItem);
    }
  }

  public boolean update(T item) {
    int currentIndex = indexOf(current, item);
    if (currentIndex == -1) {
      return false;
    }

    current.set(currentIndex, item);

    int newIndex = indexOf(newItems, item);
    if (newIndex != -1) {
      newItems.set(newIndex, item);
      return true;
    }

    int modifiedIndex = indexOf(modifiedItems, item);
    if (modifiedIndex == -1) {
      modifiedItems.add(item);
    } else {
      modifiedItems.set(modifiedIndex, item);
    }
    return true;
  }

  public Snapshot<T> createSnapshot() {
    return new Snapshot<>(current, initial, newItems, removedItems, modifiedItems);
  }

  public void restoreSnapshot(Snapshot<T> snapshot) {
    Objects.requireNonNull(snapshot);
    current = new ArrayList<>(snapshot.current());
    initial = new ArrayList<>(snapshot.initial());
    newItems = new ArrayList<>(snapshot.newItems());
    removedItems = new ArrayList<>(snapshot.removedItems());
    modifiedItems = new ArrayList<>(snapshot.modifiedItems());
  }

  private boolean isModified(T item) {
    return contains(modifiedItems, item);
  }

  private boolean isCurrent(T item) {
    return contains(current, item);
  }

  private boolean isNew(T item) {
    return contains(newItems, item);
  }

  private boolean isRemoved(T item) {
    return contains(removedItems, item);
  }

  private boolean isInitial(T item) {
    return contains(initial, item);
  }

  private boolean contains(List<T> items, T item) {
    return indexOf(items, item) != -1;
  }

  private int indexOf(List<T> items, T item) {
    for (int i = 0; i < items.size(); i++) {
      if (isSameItem(items.get(i), item)) {
        return i;
      }
    }
    return -1;
  }

  private void removeFrom(List<T> items, T item) {
    items.removeIf(candidate -> isSameItem(candidate, item));
  }

  private static <T> List<T> copyOf(List<T> items) {
    return Collections.unmodifiableList(new ArrayList<>(items));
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
      current = copyOf(Objects.requireNonNull(current));
      initial = copyOf(Objects.requireNonNull(initial));
      newItems = copyOf(Objects.requireNonNull(newItems));
      removedItems = copyOf(Objects.requireNonNull(removedItems));
      modifiedItems = copyOf(Objects.requireNonNull(modifiedItems));
    }
  }
}
