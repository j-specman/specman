package classman.model.live;

import classman.model.live.event.ChangeBus;
import classman.model.live.event.ModelChange;
import classman.model.live.event.ModelListener;
import classman.model.live.undo.Edit;
import classman.model.live.undo.UndoStack;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.ElementId_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.Visibility_V001;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The model in the memory: the single truth which the trees and the editors show. It is a tree of packages, classes and
 * diagrams below a root package whose name is the name of the model, with the attributes and methods of the classes, and
 * beside it the profile with its stereotypes, the relations and the association class links.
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
  private final Map<String, AbstractElement_LIMO> elementsById = new HashMap<>();
  private final ElementList<ProfilePackage_LIMO> profilePackages = new ElementList<>(this, null);
  private final ElementList<Stereotype_LIMO> stereotypes = new ElementList<>(this, null);
  private final ElementList<Relation_LIMO> relations = new ElementList<>(this, null);
  private final ElementList<AssocLink_LIMO> assocLinks = new ElementList<>(this, null);
  private final Package_LIMO root;
  private final Settings_LIMO settings;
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
    this.settings = new Settings_LIMO(this);
    elementsById.put(ROOT_ID, root);
    elementsById.put(Settings_LIMO.ID, settings);
  }

  public Package_LIMO root() {
    return root;
  }

  public Settings_LIMO settings() {
    return settings;
  }

  /** @return the element with the ID, null if there is none */
  public AbstractElement_LIMO find(String id) {
    return elementsById.get(id);
  }

  /** @return the element with the ID if it is of the type, null if there is none or it is of another type */
  public <T extends AbstractElement_LIMO> T find(String id, Class<T> type) {
    return type.isInstance(elementsById.get(id)) ? type.cast(elementsById.get(id)) : null;
  }

  public List<Stereotype_LIMO> stereotypes() {
    return stereotypes.items();
  }

  /** @return all packages of the profile, whichever package they lie in, in the order they were made */
  public List<ProfilePackage_LIMO> profilePackages() {
    return profilePackages.items();
  }

  public List<Relation_LIMO> relations() {
    return relations.items();
  }

  public List<AssocLink_LIMO> assocLinks() {
    return assocLinks.items();
  }

  /** @return all diagrams of the model in the order of the tree */
  public List<Diagram_LIMO> diagrams() {
    List<Diagram_LIMO> diagrams = new ArrayList<>();
    for (AbstractElement_LIMO each : root.selfAndDescendants()) {
      if (each instanceof Diagram_LIMO diagram) {
        diagrams.add(diagram);
      }
    }
    return diagrams;
  }

  /** @return all classes, interfaces and enums of the model in the order of the tree */
  public List<Classifier_LIMO> classifiers() {
    List<Classifier_LIMO> classifiers = new ArrayList<>();
    for (AbstractElement_LIMO each : root.selfAndDescendants()) {
      if (each instanceof Classifier_LIMO classifier) {
        classifiers.add(classifier);
      }
    }
    return classifiers;
  }

  // ---- the tree ----

  public Package_LIMO createPackage(Package_LIMO parent, String name) {
    return createPackage(parent, newId(), name);
  }

  /** @param id the ID which the element has in the file */
  public Package_LIMO createPackage(Package_LIMO parent, String id, String name) {
    return appendNew(parent.childList(), new Package_LIMO(this, id, name));
  }

  public Classifier_LIMO createClassifier(Package_LIMO parent, ClassKind_V001 kind, String name) {
    return createClassifier(parent, newId(), kind, name);
  }

  public Classifier_LIMO createClassifier(Package_LIMO parent, String id, ClassKind_V001 kind, String name) {
    return appendNew(parent.childList(), new Classifier_LIMO(this, id, kind, name));
  }

  public Diagram_LIMO createDiagram(Package_LIMO parent, String kind, String name, String source) {
    return createDiagram(parent, newId(), kind, name, source);
  }

  public Diagram_LIMO createDiagram(Package_LIMO parent, String id, String kind, String name, String source) {
    return appendNew(parent.childList(), new Diagram_LIMO(this, id, kind, name, source));
  }

  /** Takes the node and everything below it out of the model. Relations and links which end at it are not touched, see
   * {@link #scopeOfDeleting(List)} for what a deletion has to take along. */
  public void remove(AbstractNode_LIMO node) {
    Package_LIMO parent = checkRemovable(node);
    removeRecorded(parent.childList(), node);
  }

  /** @return what goes if the elements are deleted: nodes with what lies below them, relations and association class
   * links, and the relations and links which depend on any of it */
  public DeletionScope scopeOfDeleting(List<? extends AbstractElement_LIMO> targets) {
    for (AbstractElement_LIMO target : targets) {
      if (target instanceof AbstractNode_LIMO node) {
        checkRemovable(node);
      }
    }
    return new DeletionScope(this, targets);
  }

  /** Deletes everything of the scope as one undo step.
   * @param alsoDo is run in the same step, before anything is taken out of the model, for whoever keeps something else
   * which depends on what goes */
  public void delete(DeletionScope scope, Runnable alsoDo) {
    compose(() -> {
      alsoDo.run();
      scope.assocLinks().forEach(this::removeAssocLink);
      scope.relations().forEach(this::removeRelation);
      scope.rootNodes().forEach(this::remove);
    });
  }

  /**
   * Moves the node, with everything below it, into another package or to another place in the same one. A move is one
   * step for undo.
   * @param index the place among the children of the new parent after the node has been taken out of its old place
   */
  public void move(AbstractNode_LIMO node, Package_LIMO newParent, int index) {
    Package_LIMO parent = checkRemovable(node);
    if (newParent.isInsideOrSame(node)) {
      throw new IllegalArgumentException("A package can't be moved into itself or into one of its packages.");
    }
    compose(() -> {
      removeRecorded(parent.childList(), node);
      insertRecorded(newParent.childList(), index, node);
    });
  }

  // ---- members of a class ----

  public Attribute_LIMO createAttribute(Classifier_LIMO classifier, Visibility_V001 visibility, String name, String type) {
    return createAttribute(classifier, newId(), visibility, name, type);
  }

  public Attribute_LIMO createAttribute(Classifier_LIMO classifier, String id, Visibility_V001 visibility, String name,
                                        String type) {
    return appendNew(classifier.memberList(), new Attribute_LIMO(this, id, visibility, name, type));
  }

  public Method_LIMO createMethod(Classifier_LIMO classifier, Visibility_V001 visibility, String name, String returnType) {
    return createMethod(classifier, newId(), visibility, name, returnType);
  }

  public Method_LIMO createMethod(Classifier_LIMO classifier, String id, Visibility_V001 visibility, String name,
                                  String returnType) {
    return appendNew(classifier.memberList(), new Method_LIMO(this, id, visibility, name, returnType));
  }

  public void removeMember(AbstractMember_LIMO member) {
    removeRecorded(member.classifier().memberList(), member);
  }

  /** Puts the member at another place among the members of its class. A move is one step for undo.
   * @param index the place after the member has been taken out of its old place */
  public void moveMember(AbstractMember_LIMO member, int index) {
    ElementList<AbstractMember_LIMO> members = member.classifier().memberList();
    compose(() -> {
      removeRecorded(members, member);
      insertRecorded(members, index, member);
    });
  }

  // ---- the profile, relations and links ----

  /** @param parent the package of the profile which the new one lies in, null for the top level */
  public ProfilePackage_LIMO createProfilePackage(ProfilePackage_LIMO parent, String name) {
    return createProfilePackage(parent, newId(), name);
  }

  /** @param id the ID which the element has in the file */
  public ProfilePackage_LIMO createProfilePackage(ProfilePackage_LIMO parent, String id, String name) {
    return appendNew(profilePackages, new ProfilePackage_LIMO(this, id, name, parent));
  }

  /** Takes the package out of the profile. What lies in it is not touched, the caller takes that out first. */
  public void removeProfilePackage(ProfilePackage_LIMO profilePackage) {
    removeRecorded(profilePackages, profilePackage);
  }

  public Stereotype_LIMO createStereotype(String name) {
    return createStereotype(newId(), name);
  }

  public Stereotype_LIMO createStereotype(String id, String name) {
    return appendNew(stereotypes, new Stereotype_LIMO(this, id, name));
  }

  public void removeStereotype(Stereotype_LIMO stereotype) {
    removeRecorded(stereotypes, stereotype);
  }

  public Relation_LIMO createRelation(RelationType_V001 type, String fromId, String toId) {
    return createRelation(newId(), type, fromId, toId);
  }

  public Relation_LIMO createRelation(String id, RelationType_V001 type, String fromId, String toId) {
    return appendNew(relations, new Relation_LIMO(this, id, type, fromId, toId));
  }

  public void removeRelation(Relation_LIMO relation) {
    removeRecorded(relations, relation);
  }

  public AssocLink_LIMO createAssocLink(String classId, String relationId) {
    return createAssocLink(newId(), classId, relationId);
  }

  public AssocLink_LIMO createAssocLink(String id, String classId, String relationId) {
    return appendNew(assocLinks, new AssocLink_LIMO(this, id, classId, relationId));
  }

  public void removeAssocLink(AssocLink_LIMO link) {
    removeRecorded(assocLinks, link);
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

  /** Notes that the model, as it is now, has been saved. */
  public void markSaved() {
    undoStack.markSavePoint();
  }

  /** @return whether the model is in the state in which it was saved, which is also so after undo or redo has led back to
   * it. A model which was never marked as saved is in it as long as nothing has been done. */
  public boolean isAtSavedState() {
    return undoStack.isAtSavePoint();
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

  /** Runs the work without recording what it does: the listeners are told, but it is no step of the history. */
  void runUnrecorded(Runnable work) {
    undoStack.runPaused(work);
  }

  void record(Edit edit) {
    undoStack.record(edit);
  }

  void fire(ModelChange change) {
    bus.fire(change);
  }

  void assertNotDelivering() {
    bus.assertNotDelivering();
  }

  void register(AbstractElement_LIMO element) {
    for (AbstractElement_LIMO each : element.selfAndDescendants()) {
      elementsById.put(each.id(), each);
    }
  }

  void unregister(AbstractElement_LIMO element) {
    for (AbstractElement_LIMO each : element.selfAndDescendants()) {
      elementsById.remove(each.id());
    }
  }

  // ---- details ----

  private <E extends AbstractElement_LIMO, N extends E> N appendNew(ElementList<E> list, N element) {
    assertNotDelivering();
    if (elementsById.containsKey(element.id())) {
      throw new IllegalArgumentException("The ID " + element.id() + " is taken.");
    }
    insertRecorded(list, list.size(), element);
    return element;
  }

  private <E extends AbstractElement_LIMO> void insertRecorded(ElementList<E> list, int index, E element) {
    assertNotDelivering();
    list.insert(index, element);
    record(new InsertedEdit<>(list, index, element));
  }

  private <E extends AbstractElement_LIMO> void removeRecorded(ElementList<E> list, E element) {
    assertNotDelivering();
    int index = list.indexOf(element);
    list.remove(element);
    record(new RemovedEdit<>(list, index, element));
  }

  private Package_LIMO checkRemovable(AbstractNode_LIMO node) {
    if (node == root || node.parent() == null) {
      throw new IllegalArgumentException("The root, and a node which is not in the model, can't be taken out of it.");
    }
    return node.parent();
  }

  /** @return an ID which no element of the model has, for an element which is made with its ID given */
  public String newId() {
    String id = ElementId_V001.random(random);
    while (elementsById.containsKey(id)) {
      id = ElementId_V001.random(random);
    }
    return id;
  }
}
