package classman.model.live;

import classman.model.live.event.ChangeBus;
import classman.model.live.event.ModelChange;
import classman.model.live.event.ModelListener;
import classman.model.live.undo.Edit;
import classman.model.live.undo.UndoStack;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.ElementId_V001;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The model in the memory: the single truth which the trees and the editors show. It is a tree of packages, classes and
 * diagrams below a root package whose name is the name of the model, and the profile with its stereotypes.
 * <p>
 * The model is changed only through its methods and the properties of its elements. Each change is recorded for undo and
 * told to the listeners. {@link #compose(Runnable)} makes several changes one undo step and one bundle for the listeners,
 * and so do {@link #undo()} and {@link #redo()}. The model needs no Swing; whoever uses it from a window does so on the
 * thread of the window.
 */
public class ClassmanModel_LIMO {
  /** The ID of the root package, which is no ID of the file. */
  public static final String ROOT_ID = "root";

  private final Random random;
  private final Map<String, Element_LIMO> elementsById = new HashMap<>();
  private final List<Stereotype_LIMO> stereotypes = new ArrayList<>();
  private final Package_LIMO root;
  private final UndoStack undoStack = new UndoStack();
  private final ChangeBus bus = new ChangeBus();

  /** @param name the name of the model, which is the name of the root package */
  public ClassmanModel_LIMO(String name) {
    this(name, new Random());
  }

  /** @param random makes the IDs of new elements, a seeded one makes them the same on every run */
  public ClassmanModel_LIMO(String name, Random random) {
    this.random = random;
    this.root = new Package_LIMO(this, ROOT_ID, name);
    elementsById.put(ROOT_ID, root);
  }

  public Package_LIMO root() {
    return root;
  }

  /** @return the element with the ID, null if there is none */
  public Element_LIMO find(String id) {
    return elementsById.get(id);
  }

  public List<Stereotype_LIMO> stereotypes() {
    return Collections.unmodifiableList(stereotypes);
  }

  // ---- creating, removing and moving ----

  public Package_LIMO createPackage(Package_LIMO parent, String name) {
    return createPackage(parent, newId(), name);
  }

  /** @param id the ID which the element has in the file */
  public Package_LIMO createPackage(Package_LIMO parent, String id, String name) {
    return insertNew(parent, new Package_LIMO(this, id, name));
  }

  public Classifier_LIMO createClassifier(Package_LIMO parent, ClassKind_V001 kind, String name) {
    return createClassifier(parent, newId(), kind, name);
  }

  public Classifier_LIMO createClassifier(Package_LIMO parent, String id, ClassKind_V001 kind, String name) {
    return insertNew(parent, new Classifier_LIMO(this, id, kind, name));
  }

  public Diagram_LIMO createDiagram(Package_LIMO parent, String kind, String name, String source) {
    return createDiagram(parent, newId(), kind, name, source);
  }

  public Diagram_LIMO createDiagram(Package_LIMO parent, String id, String kind, String name, String source) {
    return insertNew(parent, new Diagram_LIMO(this, id, kind, name, source));
  }

  /** Takes the node and everything below it out of the model. */
  public void remove(Node_LIMO node) {
    assertNotDelivering();
    Package_LIMO parent = checkRemovable(node);
    int index = parent.children().indexOf(node);
    parent.removeInternal(node);
    record(new NodeRemovedEdit(parent, index, node));
  }

  /**
   * Moves the node, with everything below it, into another package or to another place in the same one. A move is one
   * step for undo.
   * @param index the place among the children of the new parent after the node has been taken out of its old place
   */
  public void move(Node_LIMO node, Package_LIMO newParent, int index) {
    checkRemovable(node);
    if (newParent.isInsideOrSame(node)) {
      throw new IllegalArgumentException("A package can't be moved into itself or into one of its packages.");
    }
    compose(() -> {
      remove(node);
      insert(newParent, index, node);
    });
  }

  public Stereotype_LIMO createStereotype(String name) {
    return createStereotype(newId(), name);
  }

  public Stereotype_LIMO createStereotype(String id, String name) {
    assertNotDelivering();
    checkIdFree(id);
    Stereotype_LIMO stereotype = new Stereotype_LIMO(this, id, name);
    int index = stereotypes.size();
    insertStereotypeInternal(index, stereotype);
    record(new StereotypeInsertedEdit(this, index, stereotype));
    return stereotype;
  }

  public void removeStereotype(Stereotype_LIMO stereotype) {
    assertNotDelivering();
    int index = stereotypes.indexOf(stereotype);
    removeStereotypeInternal(stereotype);
    record(new StereotypeRemovedEdit(this, index, stereotype));
  }

  // ---- steps, undo and the listeners ----

  /** Runs the work, which changes the model, as one undo step. The listeners are told what it did in one bundle. */
  public void compose(Runnable work) {
    assertNotDelivering();
    bus.hold(() -> undoStack.compose(work));
  }

  public void undo() {
    assertNotDelivering();
    bus.hold(undoStack::undo);
  }

  public void redo() {
    assertNotDelivering();
    bus.hold(undoStack::redo);
  }

  public boolean canUndo() {
    return undoStack.canUndo();
  }

  public boolean canRedo() {
    return undoStack.canRedo();
  }

  /** Forgets the history, for a model which was loaded again. */
  public void discardHistory() {
    undoStack.discardAll();
  }

  /** @param listener is run when it has changed whether something can be undone or redone */
  public void addUndoStateListener(Runnable listener) {
    undoStack.addStateListener(listener);
  }

  public void addListener(ModelListener listener) {
    bus.addListener(listener);
  }

  public void removeListener(ModelListener listener) {
    bus.removeListener(listener);
  }

  /** Runs the work, which builds the model, without history and without telling anybody: the way to load a model. */
  public void buildQuietly(Runnable work) {
    bus.runSilently(() -> undoStack.runPaused(work));
  }

  // ---- for the elements and their edits ----

  void record(Edit edit) {
    undoStack.record(edit);
  }

  void fire(ModelChange change) {
    bus.fire(change);
  }

  void assertNotDelivering() {
    bus.assertNotDelivering();
  }

  void register(Node_LIMO node) {
    for (Node_LIMO each : node.selfAndDescendants()) {
      elementsById.put(each.id(), each);
    }
  }

  void unregister(Node_LIMO node) {
    for (Node_LIMO each : node.selfAndDescendants()) {
      elementsById.remove(each.id());
    }
  }

  void insertStereotypeInternal(int index, Stereotype_LIMO stereotype) {
    stereotypes.add(index, stereotype);
    elementsById.put(stereotype.id(), stereotype);
    fire(ModelChange.added(stereotype, null, index));
  }

  void removeStereotypeInternal(Stereotype_LIMO stereotype) {
    int index = stereotypes.indexOf(stereotype);
    stereotypes.remove(index);
    elementsById.remove(stereotype.id());
    fire(ModelChange.removed(stereotype, null, index));
  }

  // ---- details ----

  private <N extends Node_LIMO> N insertNew(Package_LIMO parent, N node) {
    assertNotDelivering();
    checkIdFree(node.id());
    insert(parent, parent.children().size(), node);
    return node;
  }

  private void insert(Package_LIMO parent, int index, Node_LIMO node) {
    assertNotDelivering();
    parent.insertInternal(index, node);
    record(new NodeInsertedEdit(parent, index, node));
  }

  private Package_LIMO checkRemovable(Node_LIMO node) {
    if (node == root || node.parent() == null) {
      throw new IllegalArgumentException("The root, and a node which is not in the model, can't be taken out of it.");
    }
    return node.parent();
  }

  private void checkIdFree(String id) {
    if (elementsById.containsKey(id)) {
      throw new IllegalArgumentException("The ID " + id + " is taken.");
    }
  }

  private String newId() {
    String id = ElementId_V001.random(random);
    while (elementsById.containsKey(id)) {
      id = ElementId_V001.random(random);
    }
    return id;
  }
}
