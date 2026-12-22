package io.plutex.core.ddd.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.plutex.core.ddd.model.TrackedCollection.Snapshot;
import io.plutex.core.ddd.model.TrackedCollection.TrackedCollectionView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.Test;

public class TrackedCollectionTest {
  private static final Item A = new Item("a", "Apple");
  private static final Item A2 = new Item("a", "Avocado");
  private static final Item A3 = new Item("a", "Apricot");
  private static final Item B = new Item("b", "Banana");
  private static final Item C = new Item("c", "Cherry");
  private static final Item D = new Item("d", "Durian");

  @Test
  public void constructor_treatsInitialItemsAsUnchanged() {
    var items = new Items(List.of(A, B));
    assertEquals(List.of(A, B), items.getItems());
    assertNoChanges(items);
  }

  @Test
  public void constructor_treatsNullAsEmpty() {
    var items = new Items(null);
    assertEquals(List.of(), items.getItems());
    assertNoChanges(items);
  }

  @Test
  public void constructor_rejectsNullElements() {
    assertThrows(NullPointerException.class, () -> new Items(Arrays.asList(A, null)));
  }

  @Test
  public void firstAccess_rejectsDuplicateInitialIdsBeforeReadingOrWriting() {
    var items = new Items(List.of(A, A2));
    assertThrows(IllegalArgumentException.class, items::getItems);
    assertThrows(IllegalArgumentException.class, items::getModifiedItems);
    assertThrows(IllegalArgumentException.class, () -> items.remove(A));
    assertThrows(IllegalArgumentException.class, items::clear);
    assertThrows(IllegalArgumentException.class, items::createSnapshot);
  }

  @Test
  public void nullItems_areRejectedEvenWhenTheCollectionIsEmpty() {
    var items = new Items(List.of());
    assertThrows(NullPointerException.class, () -> items.add(null));
    assertThrows(NullPointerException.class, () -> items.remove(null));
    assertThrows(NullPointerException.class, () -> items.update(null));
    assertThrows(NullPointerException.class, () -> items.exists(null));
    assertEquals(List.of(), items.getItems());
    assertNoChanges(items);
  }

  @Test
  public void constructor_isIsolatedFromTheSourceCollection() {
    var source = new ArrayList<>(List.of(A));
    var items = new Items(source);
    source.clear();
    assertEquals(List.of(A), items.getItems());
  }

  @Test
  public void add_tracksAnUnknownItemAsNew() {
    var items = new Items(List.of(A));
    items.add(B);
    assertEquals(List.of(A, B), items.getItems());
    assertChanges(items, List.of(B), List.of(), List.of());
  }

  @Test
  public void add_ignoresAnItemAlreadyPresent() {
    var items = new Items(List.of(A));
    items.add(A2);
    assertEquals(List.of(A), items.getItems());
    assertNoChanges(items);
  }

  @Test
  public void add_checksIdentityIndependentlyOfAnOverriddenExists() {
    var items =
        new Items(List.of(A)) {
          @Override
          public boolean exists(Item item) {
            return false;
          }
        };

    items.add(A2);

    assertEquals(List.of(A), items.getItems());
    assertNoChanges(items);
  }

  @Test
  public void update_tracksTheLatestStateOfAnInitialItem() {
    var items = new Items(List.of(A, B));
    assertTrue(items.update(A2));
    assertTrue(items.update(A3));
    assertEquals(List.of(A3, B), items.getItems());
    assertChanges(items, List.of(), List.of(A3), List.of());
  }

  @Test
  public void update_keepsANewItemNew() {
    var items = new Items(List.of());
    items.add(A);
    assertTrue(items.update(A2));
    assertEquals(List.of(A2), items.getItems());
    assertChanges(items, List.of(A2), List.of(), List.of());
  }

  @Test
  public void update_ignoresAnUnknownItem() {
    var items = new Items(List.of(A));
    assertFalse(items.update(B));
    assertEquals(List.of(A), items.getItems());
    assertNoChanges(items);
  }

  @Test
  public void remove_tracksAnInitialItemAsRemoved() {
    var items = new Items(List.of(A, B));
    items.remove(A);
    assertEquals(List.of(B), items.getItems());
    assertChanges(items, List.of(), List.of(), List.of(A));
  }

  @Test
  public void remove_cancelsOutANewItem() {
    var items = new Items(List.of(A));
    items.add(B);
    items.remove(B);
    assertEquals(List.of(A), items.getItems());
    assertNoChanges(items);
  }

  @Test
  public void remove_reportsAModifiedItemOnlyAsRemoved() {
    var items = new Items(List.of(A));
    items.update(A2);
    items.remove(A);
    assertChanges(items, List.of(), List.of(), List.of(A2));
    var snapshot = items.createSnapshot();
    assertEquals(List.of(), snapshot.modifiedItems());
    assertEquals(List.of(A2), snapshot.removedItems());
  }

  @Test
  public void remove_ignoresAnUnknownItem() {
    var items = new Items(List.of(A));
    items.remove(B);
    assertEquals(List.of(A), items.getItems());
    assertNoChanges(items);
  }

  @Test
  public void add_tracksARestoredInitialItemAsModified() {
    var items = new Items(List.of(A));
    items.remove(A);
    items.add(A2);
    assertEquals(List.of(A2), items.getItems());
    assertChanges(items, List.of(), List.of(A2), List.of());
  }

  @Test
  public void add_keepsAModifiedItemModifiedAfterItsRemoval() {
    var items = new Items(List.of(A));
    items.update(A2);
    items.remove(A2);
    items.add(A3);
    assertEquals(List.of(A3), items.getItems());
    assertChanges(items, List.of(), List.of(A3), List.of());
  }

  @Test
  public void clear_removesInitialItemsAndDiscardsNewItems() {
    var items = new Items(List.of(A, B));
    items.add(C);
    items.clear();
    assertEquals(List.of(), items.getItems());
    assertChanges(items, List.of(), List.of(), List.of(A, B));
  }

  @Test
  public void clear_callsOverriddenRemoveInCurrentItemOrder() {
    var calls = new ArrayList<Item>();
    var items =
        new Items(List.of(A, B)) {
          @Override
          public void remove(Item item) {
            calls.add(item);
            super.remove(item);
          }
        };
    items.update(A2);
    items.add(C);

    items.clear();

    assertEquals(List.of(A2, B, C), calls);
    assertChanges(items, List.of(), List.of(), List.of(A2, B));
  }

  @Test
  public void clear_preservesRemovalOrderAndTheLatestItemState() {
    var items = new Items(List.of(A, B));
    items.remove(B);
    items.update(A2);
    items.add(C);
    items.clear();

    var snapshot = items.createSnapshot();
    assertEquals(List.of(), snapshot.current());
    assertEquals(List.of(), snapshot.newItems());
    assertEquals(List.of(), snapshot.modifiedItems());
    assertEquals(List.of(B, A2), snapshot.removedItems());
  }

  @Test
  public void createSnapshot_listsModificationsInCurrentItemOrder() {
    var items = new Items(List.of(A, B));
    var b2 = new Item("b", "Blackberry");
    items.update(b2);
    items.update(A2);
    assertEquals(List.of(A2, b2), items.getModifiedItems());
    assertEquals(items.getModifiedItems(), items.createSnapshot().modifiedItems());

    items.add(C);
    assertEquals(List.of(A2, b2), items.getModifiedItems());
    assertEquals(items.getModifiedItems(), items.createSnapshot().modifiedItems());
  }

  @Test
  public void restoreSnapshot_usesCurrentVersionsForNewAndModifiedItems() {
    var items = new Items(List.of());
    var b2 = new Item("b", "Blackberry");
    var snapshot = new Snapshot<>(List.of(A2, b2), List.of(A), List.of(B), List.of(), List.of(A));
    items.restoreSnapshot(snapshot);
    assertChanges(items, List.of(b2), List.of(A2), List.of());
  }

  @Test
  public void restoreSnapshot_keepsTheViewLiveAndPreservesRemovalOrderAndVersions() {
    var items = new Items(List.of());
    var view = items.asReadOnly();
    var b2 = new Item("b", "Blackberry");
    var snapshot =
        new Snapshot<>(
            List.of(C, A2), List.of(A, B, C, D), List.of(), List.of(D, b2), List.of(A, C));

    items.restoreSnapshot(snapshot);

    assertEquals(List.of(C, A2), view.getItems());
    assertChanges(view, List.of(), List.of(C, A2), List.of(D, b2));
    items.add(B);
    assertChanges(view, List.of(), List.of(C, A2, B), List.of(D));
  }

  @Test
  public void restoreSnapshot_rejectsInconsistentChangesWithoutReplacingExistingState() {
    var items = itemsWithEveryKindOfChange();
    var before = items.createSnapshot();
    List<Snapshot<Item>> invalid =
        List.of(
            new Snapshot<>(List.of(A, A2), List.of(A), List.of(), List.of(), List.of()),
            new Snapshot<>(List.of(A), List.of(A, A2), List.of(), List.of(), List.of()),
            new Snapshot<>(List.of(A, B), List.of(), List.of(A, A2), List.of(), List.of()),
            new Snapshot<>(List.of(), List.of(A, B), List.of(), List.of(A, A2), List.of()),
            new Snapshot<>(List.of(A, B), List.of(A, B), List.of(), List.of(), List.of(A, A2)),
            new Snapshot<>(List.of(A), List.of(), List.of(A), List.of(), List.of(A)),
            new Snapshot<>(List.of(), List.of(A), List.of(), List.of(A2), List.of(A2)),
            new Snapshot<>(List.of(B), List.of(A), List.of(B), List.of(), List.of()));

    for (var snapshot : invalid) {
      assertThrows(IllegalArgumentException.class, () -> items.restoreSnapshot(snapshot));
      assertEquals(before, items.createSnapshot());
    }
  }

  @Test
  public void restoreSnapshot_revertsItemsAndTrackedChanges() {
    var items = itemsWithEveryKindOfChange();
    var snapshot = items.createSnapshot();
    items.clear();
    items.add(D);

    items.restoreSnapshot(snapshot);

    assertEquals(List.of(A2, C), items.getItems());
    assertChanges(items, List.of(C), List.of(A2), List.of(B));
  }

  @Test
  public void restoreSnapshot_canBeRepeatedFromTheSameSnapshot() {
    var items = itemsWithEveryKindOfChange();
    var snapshot = items.createSnapshot();
    items.restoreSnapshot(snapshot);
    items.clear();

    items.restoreSnapshot(snapshot);

    assertEquals(List.of(A2, C), items.getItems());
    assertChanges(items, List.of(C), List.of(A2), List.of(B));
  }

  @Test
  public void restoreSnapshot_remembersWhichItemsAreInitial() {
    var snapshot = new Items(List.of(A)).createSnapshot();
    var items = new Items(List.of());
    items.restoreSnapshot(snapshot);
    items.remove(A);
    items.add(A);
    assertChanges(items, List.of(), List.of(A), List.of());
  }

  @Test
  public void asReadOnly_reflectsLaterChanges() {
    var items = new Items(List.of(A, B));
    var view = items.asReadOnly();
    assertFalse(view.hasChanges());

    items.update(A2);
    items.remove(B);
    items.add(C);

    assertEquals(List.of(A2, C), view.getItems());
    assertChanges(view, List.of(C), List.of(A2), List.of(B));
  }

  @Test
  public void asReadOnly_exposesUnmodifiableLists() {
    var view = itemsWithEveryKindOfChange().asReadOnly();
    assertThrows(UnsupportedOperationException.class, () -> view.getItems().clear());
    assertThrows(UnsupportedOperationException.class, () -> view.getNewItems().clear());
    assertThrows(UnsupportedOperationException.class, () -> view.getModifiedItems().clear());
    assertThrows(UnsupportedOperationException.class, () -> view.getRemovedItems().clear());
  }

  private static Items itemsWithEveryKindOfChange() {
    var items = new Items(List.of(A, B));
    items.update(A2);
    items.remove(B);
    items.add(C);
    return items;
  }

  private static void assertNoChanges(Items items) {
    assertEquals(List.of(), items.getNewItems());
    assertEquals(List.of(), items.getModifiedItems());
    assertEquals(List.of(), items.getRemovedItems());
    assertFalse(items.hasChanges());
  }

  private static void assertChanges(
      Items items, List<Item> newItems, List<Item> modifiedItems, List<Item> removedItems) {
    assertChanges(items.asReadOnly(), newItems, modifiedItems, removedItems);
  }

  private static void assertChanges(
      TrackedCollectionView<Item> view,
      List<Item> newItems,
      List<Item> modifiedItems,
      List<Item> removedItems) {
    assertEquals(newItems, view.getNewItems());
    assertEquals(modifiedItems, view.getModifiedItems());
    assertEquals(removedItems, view.getRemovedItems());
    assertTrue(view.hasChanges());
  }

  private record Item(String id, String name) {}

  private static class Items extends TrackedCollection<Item> {
    private Items(Collection<Item> initial) {
      super(initial);
    }

    @Override
    protected boolean isSameItem(Item left, Item right) {
      return left.id().equals(right.id());
    }
  }
}
