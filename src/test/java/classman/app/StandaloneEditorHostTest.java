package classman.app;

import classman.diagram.classdiagram.editor.ClassEditorHost;
import classman.diagram.classdiagram.editor.DiagramEditing;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The editor of a diagram in the stand-alone application works on the model: its stereotypes are those of the profile,
 * and what it does is part of the one history of the model. */
class StandaloneEditorHostTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String BARE = "classdiagram {\n  class A (11111111) at(10, 60)\n}";
  private static final String FILE_WITH_ENTITY =
    "classdiagram {\n  class A (11111111) at(10, 60) <<Entity>> (7b2f90c1)\n}";

  private ClassmanModel_LIMO model;
  private Stereotype_LIMO entity;
  private Diagram_LIMO diagram;
  private StandaloneEditorHost host;
  private final AtomicInteger refreshes = new AtomicInteger();
  private final AtomicInteger redraws = new AtomicInteger();

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    entity = model.createStereotype("7b2f90c1", "Entity");
    diagram = model.createDiagram(model.root(), "classdiagram", "Overview", BARE);
    ProfileStereotypes profile = new ProfileStereotypes(model);
    host = new StandaloneEditorHost(model, diagram, new ClassDiagramStereotypeTranslation(profile));
    host.whenSourceChanged(refreshes::incrementAndGet);
    host.whenLookChanged(redraws::incrementAndGet);
  }

  /** The editor chooses the stereotype by name, the file keeps its ID, and the editor doesn't reload what it wrote. */
  @Test
  void chosenStereotypeIsStoredByItsId() throws Exception {
    DiagramEditing editing = editingOf(BARE);

    editing.setStereotypeConfig(editing.selectedClass(), "Entity");

    assertTrue(diagram.source.get().contains("<<Entity>> (7b2f90c1)"));
    assertFalse(diagram.source.get().contains(":Entity"));
    assertEquals(editing.source(), host.source());
    assertTrue(host.source().contains("<<:Entity>>"));
  }

  /** The profile is renamed, and the diagram shows the new name without being changed itself. */
  @Test
  void renamedStereotypeShowsInDiagram() {
    diagram.source.set(FILE_WITH_ENTITY);
    redraws.set(0);

    entity.name.set("Table");

    assertTrue(host.source().contains("<<:Table>>"));
    assertEquals(FILE_WITH_ENTITY, diagram.source.get());
    assertEquals(1, redraws.get());
  }

  /** A reference which the profile doesn't know, and a stereotype ID which it doesn't know, are kept as they are. */
  @Test
  void unknownStereotypesStay() {
    String ghostReference = "classdiagram {\n  class A (11111111) at(10, 60) <<:Ghost>>\n}";
    String ghostId = "classdiagram {\n  class A (11111111) at(10, 60) <<Ghost>> (aaaaaaaa)\n}";

    diagram.source.set(ghostId);
    assertEquals(ghostId, host.source());

    host.sourceChanged(ghostReference);
    assertEquals(ghostReference, diagram.source.get());
  }

  /** Undo is the one of the model: it takes back the last step, whoever did it, and the editor is told. */
  @Test
  void undoIsTheModelsUndo() {
    host.sourceChanged(FILE_WITH_ENTITY.replace("<<Entity>> (7b2f90c1)", "<<:Entity>>"));
    refreshes.set(0);
    assertTrue(host.canUndo());

    host.undo();

    assertEquals(BARE, diagram.source.get());
    assertEquals(1, refreshes.get());
    assertTrue(host.canRedo());
  }

  /** A class is renamed in the tree: the editor is told, and the diagram shows the new name without being changed. */
  @Test
  void renamedClassIsAnnounced() {
    Classifier_LIMO a = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");
    refreshes.set(0);

    a.name.set("B");

    assertEquals(1, refreshes.get());
    assertTrue(host.source().contains("class B (11111111)"));
    assertEquals(BARE, diagram.source.get());
  }

  /** A member of a class is added in the tree: the editor is told too. */
  @Test
  void newMemberIsAnnounced() {
    Classifier_LIMO a = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");
    refreshes.set(0);

    model.createAttribute(a, Visibility_V001.PUBLIC, "x", "int");

    assertEquals(1, refreshes.get());
    assertTrue(host.source().contains("+x"));
  }

  /** A change of something else in the model doesn't concern the editor. */
  @Test
  void otherChangesAreNotAnnounced() {
    model.createPackage(model.root(), "Core");

    assertEquals(0, refreshes.get());
  }

  /** What the profile says about a stereotype is its look in the diagram: label and fill. */
  @Test
  void profileGivesTheLook() {
    entity.label.set("Domain Entity");

    assertEquals("Domain Entity", new ProfileStereotypes(model).lookOf("Entity").label);
    assertFalse(new ProfileStereotypes(model).names().isEmpty());
    assertEquals(null, new ProfileStereotypes(model).lookOf("Ghost"));
  }

  private DiagramEditing editingOf(String source) throws Exception {
    ClassEditorHost classHost = new DiagramKinds(new StandaloneClassmanServices(new ProfileStereotypes(model)))
      .classDiagram.editorHost(host);
    DiagramEditing editing = new DiagramEditing(source, classHost);
    Rectangle2D area = editing.scene().elementAreas.get(0).area;
    editing.selectAt(new Point2D.Double(area.getCenterX(), area.getMaxY() - 2));
    return editing;
  }
}
