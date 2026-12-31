package classman.app;

import classman.diagram.common.editor.HostClass;
import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.diagram.kind.DiagramKinds;
import classman.diagram.sequencediagram.editor.SequenceDiagramEditing;
import classman.diagram.sequencediagram.model.v001.change.SequenceStereotypeReferences_V001;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.live.Classifier_LIMO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The editor of a sequence diagram in the stand-alone application works on the model: its lifelines show the names
 * which the model gives their classes and stereotypes, and what it does is part of the one history of the model. */
class StandaloneSequenceHostTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String FILE = """
      sequencediagram "Flow" (bbbbbbbb) {
          lifeline A (11111111) <<Entity>> (7b2f90c1) : Old type(33333333)
          lifeline B (22222222) : Free
      }""";

  private ClassmanModel_LIMO model;
  private Classifier_LIMO customer;
  private Diagram_LIMO diagram;
  private StandaloneSequenceHost host;
  private final AtomicInteger refreshes = new AtomicInteger();
  private final AtomicInteger redraws = new AtomicInteger();

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    model.createStereotype("7b2f90c1", "Entity");
    customer = model.createClassifier(model.root(), "33333333", ClassKind_V001.CLASS, "Customer");
    diagram = model.createDiagram(model.root(), "bbbbbbbb", SEQUENCE_KIND, "Flow", FILE);
    host = new StandaloneSequenceHost(model, diagram,
      new StereotypeTranslation(new ProfileStereotypes(model), new SequenceStereotypeReferences_V001()));
    host.whenSourceChanged(refreshes::incrementAndGet);
    host.whenLookChanged(redraws::incrementAndGet);
  }

  /** The editor gets the lifeline with the name which its class has now, and the stereotype as a reference. */
  @Test
  void lifelineShowsNameOfItsClass() {
    String source = host.source();

    assertTrue(source.contains(": Customer"), source);
    assertTrue(source.contains("<<:Entity>>"), source);
    assertTrue(source.contains(": Free"), source);
    assertEquals(FILE, diagram.source.get());
  }

  /** A class is renamed in the tree: the editor is told, and the file keeps what it has. */
  @Test
  void renamedClassIsShown() {
    customer.name.set("Client");

    assertTrue(host.source().contains(": Client"));
    assertEquals(1, refreshes.get());
    assertEquals(0, redraws.get());
  }

  /** The editor stores what it did with the stereotype by ID, and doesn't reload what it wrote itself. */
  @Test
  void editedSourceIsStoredByIdAndNotReloaded() throws Exception {
    SequenceDiagramEditing editing = editingOf(host.source());
    editing.selectLifelinesOfType("33333333");

    editing.setLifelineName(editing.selectedLifeline(), "Alice");

    assertTrue(diagram.source.get().contains("lifeline Alice"), diagram.source.get());
    assertTrue(diagram.source.get().contains("<<Entity>> (7b2f90c1)"), diagram.source.get());
    assertFalse(diagram.source.get().contains(":Entity"), diagram.source.get());
    assertEquals(editing.source(), host.source());
  }

  /** Undo is the one of the model: it takes back the last step and the editor is told. */
  @Test
  void undoIsTheModelsUndo() throws Exception {
    SequenceDiagramEditing editing = editingOf(host.source());
    editing.selectLifelinesOfType("33333333");
    editing.setLifelineName(editing.selectedLifeline(), "Alice");
    refreshes.set(0);

    host.undo();

    assertEquals(FILE, diagram.source.get());
    assertEquals(1, refreshes.get());
  }

  /** The profile is renamed: the editor draws the diagram anew, the file stays as it is. */
  @Test
  void renamedStereotypeShowsInDiagram() {
    model.find("7b2f90c1", Stereotype_LIMO.class).name.set("Table");

    assertTrue(host.source().contains("<<:Table>>"));
    assertEquals(FILE, diagram.source.get());
    assertEquals(1, redraws.get());
  }

  /** What the where-used search selects: the lifelines of a class, and the lifelines and fragments with a stereotype. */
  @Test
  void usersAreSelectedTogether() throws Exception {
    String twoUsers = FILE.replace("lifeline B (22222222) : Free",
      "lifeline B (22222222) <<Entity>> (7b2f90c1)");
    diagram.source.set(twoUsers);
    SequenceDiagramEditing editing = editingOf(host.source());

    editing.selectLifelinesOfType("33333333");
    assertEquals(1, editing.selectedElements().size());

    editing.selectUsersOfStereotype(":Entity");
    assertEquals(2, editing.selectedElements().size());
    assertTrue(editing.selectionArea().getWidth() > 0);
  }

  /** A class which a change set has marked as removed: the type of its lifelines shows as removed, struck through, with
   * the name of the class as backup, instead of staying as if nothing happened. */
  @Test
  void typeOfRemovedClassShowsAsRemoved() {
    customer.change.set(new ChangeModel_V001(ChangeType_V001.REMOVED, "yellow"));

    String source = host.source();

    assertTrue(source.contains(": \"\" was(yellow, Customer) type(33333333)"), source);
    assertEquals(FILE, diagram.source.get());
  }

  /** What the editor reports back of that mark isn't stored, so that taking the mark back in the model (undo, reject)
   * takes it out of the diagram. */
  @Test
  void typeMarkOfModelIsNotStoredBack() {
    customer.change.set(new ChangeModel_V001(ChangeType_V001.REMOVED, "yellow"));

    host.sourceChanged(host.source());
    customer.change.set(null);

    assertTrue(diagram.source.get().contains(": Customer type(33333333)"), diagram.source.get());
    assertFalse(diagram.source.get().contains("was("), diagram.source.get());
  }

  /** A mark which the lifeline has on its type itself is the diagram's own and is not replaced. */
  @Test
  void ownTypeMarkStays() {
    diagram.source.set(FILE.replace(": Old type(33333333)", ": Other was(blue, Old) type(33333333)"));
    customer.change.set(new ChangeModel_V001(ChangeType_V001.REMOVED, "yellow"));

    assertTrue(host.source().contains("was(blue, Old)"), host.source());
    assertFalse(host.source().contains("yellow"), host.source());
  }

  /** The classes which the editor offers for a lifeline are those of the model, by name. */
  @Test
  void offersClassesOfModel() {
    model.createClassifier(model.root(), "44444444", ClassKind_V001.CLASS, "account");

    assertEquals(List.of("account", "Customer"), host.classes().stream().map(HostClass::name).toList());
  }

  /** A class dropped on the diagram is stored with its ID, so that the lifeline follows when the class is renamed. */
  @Test
  void droppedClassFollowsRenaming() throws Exception {
    SequenceDiagramEditing editing = editingOf(host.source());

    editing.newLifelineOfClass(600, host.classes().get(0));
    editing.completeLifeline("alice");
    customer.name.set("Client");

    assertTrue(diagram.source.get().contains("type(33333333)"), diagram.source.get());
    assertTrue(host.source().contains("lifeline alice"), host.source());
    assertTrue(host.source().contains(": Client"), host.source());
  }

  private SequenceDiagramEditing editingOf(String source) throws Exception {
    return new SequenceDiagramEditing(source,
      new DiagramKinds(new StandaloneClassmanServices(new ProfileStereotypes(model))).sequenceDiagram.editorHost(host));
  }
}
