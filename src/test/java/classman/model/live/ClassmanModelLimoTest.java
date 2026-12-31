package classman.model.live;

import classman.model.v001.shared.ClassKind_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The live model tells what changes in bundles, and takes every change back and does it again. */
class ClassmanModelLimoTest {
  private final RecordingListener listener = new RecordingListener();
  private ClassmanModel_LIMO model;
  private Package_LIMO billing;
  private Package_LIMO core;
  private Classifier_LIMO kunde;
  private Classifier_LIMO konto;

  /** Bank / Billing, Core / Kunde, Konto: the model is built before the listener is added. */
  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(1));
    billing = model.createPackage(model.root(), "Billing");
    core = model.createPackage(model.root(), "Core");
    kunde = model.createClassifier(core, ClassKind_V001.CLASS, "Kunde");
    konto = model.createClassifier(core, ClassKind_V001.CLASS, "Konto");
    model.addListener(listener);
  }

  /** A new value is told once, and undo and redo tell it again. */
  @Test
  void renameUndoRedo() {
    kunde.name.set("Customer");

    assertEquals(List.of(List.of("CHANGED name of Customer")), listener.bundles);
    listener.clear();
    model.undo();
    assertEquals("Kunde", kunde.name.get());
    assertEquals(List.of(List.of("CHANGED name of Kunde")), listener.bundles);
    listener.clear();
    model.redo();
    assertEquals("Customer", kunde.name.get());
    assertEquals(List.of(List.of("CHANGED name of Customer")), listener.bundles);
  }

  /** The same value again tells nobody and leaves no entry in the history. */
  @Test
  void unchangedValue() {
    model.discardHistory();

    kunde.name.set("Kunde");

    assertEquals(List.of(), listener.bundles);
    assertFalse(model.canUndo());
  }

  /** A new node is found by its ID, and undo takes it out of the model again. */
  @Test
  void createdNode() {
    Package_LIMO archive = model.createPackage(billing, "Archive");

    assertSame(archive, model.find(archive.id()));
    assertSame(billing, archive.parent());
    assertEquals(List.of(List.of("ADDED Archive in Billing at 0")), listener.bundles);
    model.undo();
    assertNull(model.find(archive.id()));
    assertEquals(List.of(), billing.children());
  }

  /** Taking out a package takes everything below it out of the ID index, and undo brings all of it back. */
  @Test
  void removedPackageWithContent() {
    model.remove(core);

    assertNull(model.find(kunde.id()));
    assertEquals(List.of(List.of("REMOVED Core in Bank at 1")), listener.bundles);
    model.undo();
    assertSame(kunde, model.find(kunde.id()));
    assertEquals(List.of(billing, core), model.root().children());
    assertEquals(List.of(kunde, konto), core.children());
  }

  /** Composed changes are one bundle and one step of undo. */
  @Test
  void composedRemoval() {
    model.compose(() -> {
      model.remove(kunde);
      model.remove(konto);
    });

    assertEquals(List.of(List.of("REMOVED Kunde in Core at 0", "REMOVED Konto in Core at 0")), listener.bundles);
    model.undo();
    assertEquals(List.of(kunde, konto), core.children());
  }

  /** A move is a removal and an insertion in one bundle, and one step of undo. */
  @Test
  void movedClass() {
    model.move(kunde, billing, 0);

    assertSame(billing, kunde.parent());
    assertEquals(List.of(List.of("REMOVED Kunde in Core at 0", "ADDED Kunde in Billing at 0")), listener.bundles);
    model.undo();
    assertSame(core, kunde.parent());
    assertEquals(List.of(kunde, konto), core.children());
    assertSame(kunde, model.find(kunde.id()));
  }

  /** A package can't go into itself or below itself. */
  @Test
  void movedIntoItself() {
    Package_LIMO inner = model.createPackage(core, "Inner");

    assertThrows(IllegalArgumentException.class, () -> model.move(core, inner, 0));
    assertThrows(IllegalArgumentException.class, () -> model.move(core, core, 0));
    assertSame(model.root(), core.parent());
  }

  /** The root belongs to the model and can't be removed. */
  @Test
  void removedRoot() {
    assertThrows(IllegalArgumentException.class, () -> model.remove(model.root()));
  }

  /** A listener which changes the model while it is told is refused, and the change doesn't happen. */
  @Test
  void changeWhileTold() {
    model.addListener(changes -> konto.name.set("Account"));

    assertThrows(IllegalStateException.class, () -> kunde.name.set("Customer"));

    assertEquals("Konto", konto.name.get());
  }

  /** What is built quietly is in the model, but nobody is told and it can't be undone. */
  @Test
  void quietBuild() {
    model.discardHistory();

    model.buildQuietly(() -> model.createClassifier(billing, "0a0a0a0a", ClassKind_V001.INTERFACE, "Zahlbar"));

    assertEquals("Zahlbar", model.find("0a0a0a0a", Classifier_LIMO.class).name.get());
    assertEquals(List.of(), listener.bundles);
    assertFalse(model.canUndo());
  }

  /** An ID can be taken only once. */
  @Test
  void duplicateId() {
    assertThrows(IllegalArgumentException.class,
      () -> model.createClassifier(billing, kunde.id(), ClassKind_V001.CLASS, "Other"));
  }

  /** The profile has its own list, in which a stereotype can be added, removed and brought back. */
  @Test
  void stereotypes() {
    Stereotype_LIMO entity = model.createStereotype("Entity");
    model.removeStereotype(entity);

    assertEquals(List.of(List.of("ADDED Entity in model at 0"), List.of("REMOVED Entity in model at 0")),
      listener.bundles);
    model.undo();
    assertEquals(List.of(entity), model.stereotypes());
    assertSame(entity, model.find(entity.id()));
  }

  /** The menu is told when something can be undone or redone. */
  @Test
  void undoState() {
    int[] told = {0};
    model.addUndoStateListener(() -> told[0]++);

    kunde.name.set("Customer");
    model.undo();

    assertEquals(2, told[0]);
    assertTrue(model.canRedo());
  }

  /** Folding a package is neither a step of the history nor a message, so it doesn't change what the model is. */
  @Test
  void collapsingIsNoStep() {
    model.markSaved();

    core.setCollapsed(true);

    assertTrue(core.isCollapsed());
    assertTrue(model.isAtSavedState());
    assertTrue(listener.bundles.isEmpty());
    core.setCollapsed(false);
    assertFalse(core.isCollapsed());
  }

  /** Undo and redo lead back to the state which was marked as saved, and away from it. */
  @Test
  void savedState() {
    model.markSaved();
    assertTrue(model.isAtSavedState());

    kunde.name.set("Customer");
    assertFalse(model.isAtSavedState());
    model.undo();
    assertTrue(model.isAtSavedState());
    model.redo();
    assertFalse(model.isAtSavedState());
  }

  /** The saved state is where the history was when it was marked, however much had been done before. */
  @Test
  void savedStateAfterSteps() {
    kunde.name.set("Customer");
    model.markSaved();

    konto.name.set("Account");
    model.undo();
    assertTrue(model.isAtSavedState());
    model.undo();
    assertFalse(model.isAtSavedState());
  }

  /** A new step after going back from the saved state throws the saved state away for good. */
  @Test
  void savedStateLost() {
    kunde.name.set("Customer");
    model.markSaved();
    model.undo();

    konto.name.set("Account");
    model.undo();

    assertFalse(model.isAtSavedState());
  }

  /** Forgetting the history leaves no saved state to come back to. */
  @Test
  void savedStateAfterDiscardingHistory() {
    kunde.name.set("Customer");
    model.markSaved();

    model.discardHistory();

    assertFalse(model.isAtSavedState());
  }
}
