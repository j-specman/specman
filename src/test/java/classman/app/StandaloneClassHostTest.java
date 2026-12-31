package classman.app;

import classman.diagram.kind.ClassDiagramKind;
import classman.diagram.classdiagram.model.v001.change.StereotypeReferences_V001;
import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.diagram.classdiagram.editor.ClassEditorHost;
import classman.diagram.classdiagram.editor.DiagramEditing;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The editor of a diagram in the stand-alone application works on the model: its stereotypes are those of the profile,
 * and what it does is part of the one history of the model. */
class StandaloneClassHostTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String BARE = "classdiagram {\n  class A (11111111) at(10, 60)\n}";
  private static final String TWO_CLASSES =
    "classdiagram {\n  class A (11111111) at(10, 60)\n  class B (22222222) at(200, 60)\n}";
  private static final String FILE_WITH_ENTITY =
    "classdiagram {\n  class A (11111111) at(10, 60) <<Entity>> (7b2f90c1)\n}";

  private ClassmanModel_LIMO model;
  private Stereotype_LIMO entity;
  private Diagram_LIMO diagram;
  private StandaloneClassHost host;
  private final AtomicInteger refreshes = new AtomicInteger();
  private final AtomicInteger redraws = new AtomicInteger();

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    entity = model.createStereotype("7b2f90c1", "Entity");
    diagram = model.createDiagram(model.root(), ClassDiagramKind.KEYWORD, "Overview", BARE);
    ProfileStereotypes profile = new ProfileStereotypes(model);
    host = new StandaloneClassHost(model, diagram, new StereotypeTranslation(profile, new StereotypeReferences_V001()));
    host.whenSourceChanged(refreshes::incrementAndGet);
    host.whenLookChanged(redraws::incrementAndGet);
  }

  /** The editor can ask to show an element in the explorer of the model, which the window does. */
  @Test
  void showInModelGoesToTheWindow() {
    List<String> shown = new ArrayList<>();
    host.whenShowingInModel(shown::add);

    assertTrue(host.canShowInModel());
    host.showInModel("04de91aa");

    assertEquals(List.of("04de91aa"), shown);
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

  /** A class which the editor creates is a class of the model in the package of the diagram, with its members, and the
   * whole is one step for undo. */
  @Test
  void createdClassGoesToModel() {
    model.discardHistory();
    String withFresh = "classdiagram {\n  class A (11111111) at(10, 60)\n  class Fresh (22222222) at(200, 60) {\n"
      + "    +x : int\n  }\n}";

    host.sourceChanged(withFresh);

    Classifier_LIMO fresh = model.find("22222222", Classifier_LIMO.class);
    assertEquals("Fresh", fresh.name.get());
    assertEquals(model.root(), fresh.parent());
    assertEquals("x", fresh.attributes().get(0).name.get());
    assertFalse(diagram.source.get().contains("+x"));
    assertTrue(host.source().contains("+x"));
    model.undo();
    assertEquals(null, model.find("22222222"));
    assertEquals(BARE, diagram.source.get());
    assertFalse(model.canUndo());
  }

  /** A class is renamed in the editor, and the model has the new name. */
  @Test
  void renameInEditorGoesToModel() {
    Classifier_LIMO a = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");

    host.sourceChanged(host.source().replace("class A (", "class B ("));

    assertEquals("B", a.name.get());
    assertTrue(host.source().contains("class B ("));
  }

  /** A member which the editor hides is still a member of the model, and the diagram stores that it is hidden. */
  @Test
  void hiddenMemberStaysInModel() {
    Classifier_LIMO a = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");
    model.createAttribute(a, "0a0a0a01", Visibility_V001.PUBLIC, "x", "int");

    host.sourceChanged(host.source().replace("+x (0a0a0a01) : int", "+x (0a0a0a01) : int (hidden)"));

    assertEquals(1, a.attributes().size());
    assertTrue(diagram.source.get().contains("(hidden)"));
    assertTrue(host.source().contains("(hidden)"));
  }

  /** A member which the editor takes out of the class is taken out of the model. */
  @Test
  void deletedMemberLeavesModel() {
    Classifier_LIMO a = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");
    model.createAttribute(a, "0a0a0a01", Visibility_V001.PUBLIC, "x", "int");

    host.sourceChanged(host.source().replace("    +x (0a0a0a01) : int\n", ""));

    assertTrue(a.attributes().isEmpty());
  }

  /** The color which the user gives a class in the editor is the color of the class in the model, in every diagram. */
  @Test
  void colorFromEditorIsModelColor() {
    Classifier_LIMO a = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");

    host.sourceChanged(host.source().replace("at(10, 60)", "at(10, 60) style(fill=\"#ff0000\")"));

    assertEquals("#ff0000", a.style.get().fill);
    assertFalse(diagram.source.get().contains("#ff0000"));
  }

  /** A color which this diagram gave the class stays this diagram's own when the editor reports something else. */
  @Test
  void ownColorStaysWithDiagram() {
    Classifier_LIMO a = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");
    ElementStyleModel_V001 green = new ElementStyleModel_V001();
    green.fill = "#00ff00";
    a.style.set(green);
    diagram.source.set("classdiagram {\n  class A (11111111) at(10, 60) style(fill=\"#ff0000\")\n}");

    host.sourceChanged(host.source().replace("at(10, 60)", "at(30, 60)"));

    assertEquals("#00ff00", a.style.get().fill);
    assertTrue(diagram.source.get().contains("#ff0000"));
    assertTrue(diagram.source.get().contains("at(30, 60)"));
  }

  /** What the editor reports and gets back is the same, so that it doesn't reload and lose its selection. */
  @Test
  void editorGetsBackWhatItReported() {
    Classifier_LIMO a = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");
    model.createAttribute(a, "0a0a0a01", Visibility_V001.PUBLIC, "x", "int");
    String moved = host.source().replace("at(10, 60)", "at(30, 60)");

    host.sourceChanged(moved);

    assertEquals(moved, host.source());
  }

  /** A relation which the editor draws between two classes of the model is a relation of the model. */
  @Test
  void drawnRelationGoesToModel() {
    model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");
    model.createClassifier(model.root(), "22222222", ClassKind_V001.CLASS, "B");
    diagram.source.set(TWO_CLASSES);
    model.discardHistory();

    host.sourceChanged(host.source().replace("\n}", "\n  association (e0000009) 11111111 1 -> * 22222222 \"owns\"\n}"));

    Relation_LIMO relation = model.find("e0000009", Relation_LIMO.class);
    assertEquals("owns", relation.label.get());
    assertEquals("1", relation.fromMultiplicity.get());
    assertEquals("*", relation.toMultiplicity.get());
    assertTrue(relation.toArrow.get());
    assertEquals("11111111", relation.fromId.get());
    model.undo();
    assertEquals(null, model.find("e0000009"));
    assertFalse(model.canUndo());
  }

  /** The editor changes an association into a composition and gives it a label: the model follows. */
  @Test
  void changedRelationGoesToModel() {
    Relation_LIMO relation = modelWithRelationInDiagram();

    host.sourceChanged(host.source().replace("association (e0000009) 11111111 ->", "composition (e0000009) 11111111 ->")
      .replace("22222222\n}", "22222222 \"holds\"\n}"));

    assertEquals(RelationType_V001.COMPOSITION, relation.type.get());
    assertEquals("holds", relation.label.get());
    assertEquals(1, model.relations().size());
  }

  /** A relation is changed in the model, and the diagram which shows it shows the new text. */
  @Test
  void changedRelationShowsInDiagram() {
    Relation_LIMO relation = modelWithRelationInDiagram();
    refreshes.set(0);

    relation.label.set("owns");

    assertEquals(1, refreshes.get());
    assertTrue(host.source().contains("\"owns\""));
  }

  /** The editor makes a class the association class of a relation, which is a link in the model. */
  @Test
  void associationClassLinkGoesToModel() {
    modelWithRelationInDiagram();
    model.createClassifier(model.root(), "33333333", ClassKind_V001.CLASS, "C");
    diagram.source.set(diagram.source.get().replace("\n}", "\n  class C (33333333) at(100, 160)\n}"));

    host.sourceChanged(host.source().replace("\n}", "\n  assocclass (e000000a) 33333333 -- e0000009\n}"));

    assertEquals(1, model.assocLinks().size());
    assertEquals("33333333", model.assocLinks().get(0).classId());
    assertEquals("e000000a", model.assocLinks().get(0).id());
  }

  /** A class and a relation to it, both drawn by the editor, are both created in the model. */
  @Test
  void relationToCreatedClassGoesToModel() {
    model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");

    host.sourceChanged("classdiagram {\n  class A (11111111) at(10, 60)\n  class New (99999999) at(200, 60)\n"
      + "  association (e0000009) 11111111 -> 99999999\n}");

    assertTrue(model.find("99999999") instanceof Classifier_LIMO);
    assertTrue(model.find("e0000009") instanceof Relation_LIMO);
  }

  /** A relation to something which is not in the model can't be a relation of the model, and does no harm. */
  @Test
  void relationToUnknownEndStaysInDiagramOnly() {
    model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");

    host.sourceChanged("classdiagram {\n  class A (11111111) at(10, 60)\n  association (e0000009) 11111111 -> 88888888\n}");

    assertEquals(null, model.find("e0000009"));
    assertTrue(diagram.source.get().contains("e0000009"));
  }

  private Relation_LIMO modelWithRelationInDiagram() {
    model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");
    model.createClassifier(model.root(), "22222222", ClassKind_V001.CLASS, "B");
    Relation_LIMO relation = model.createRelation("e0000009", RelationType_V001.ASSOCIATION, "11111111", "22222222");
    relation.toArrow.set(true);
    diagram.source.set(TWO_CLASSES.replace("\n}", "\n  association (e0000009) 11111111 -> 22222222\n}"));
    return relation;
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

  /** Delete in the editor deletes the class in the model, with its relations and its places in the other diagrams. */
  @Test
  void deletedClassLeavesModelWithWhatDependsOnIt() throws Exception {
    Diagram_LIMO other = placedClasses();
    DiagramEditing editing = editingOf(host.source());

    editing.deleteSelected();

    assertNull(model.find("11111111"));
    assertTrue(model.relations().isEmpty());
    assertNotNull(model.find("22222222"));
    assertFalse(diagram.source.get().contains("11111111"), diagram.source.get());
    assertFalse(other.source.get().contains("11111111"), other.source.get());
    assertFalse(other.source.get().contains("33333333"), other.source.get());
    assertTrue(other.source.get().contains("22222222"), other.source.get());
    model.undo();
    assertNotNull(model.find("11111111"));
    assertEquals(1, model.relations().size());
    assertTrue(diagram.source.get().contains("11111111"), diagram.source.get());
    assertTrue(other.source.get().contains("11111111"), other.source.get());
  }

  /** The user is told about the relations and the other diagrams, but not about the diagram of the editor. */
  @Test
  void warningNamesOtherDiagramsOnly() throws Exception {
    placedClasses();
    List<DeletionWarning> asked = new ArrayList<>();
    host.askBeforeDeleting(warning -> {
      asked.add(warning);
      return true;
    });

    editingOf(host.source()).deleteSelected();

    assertEquals(1, asked.size());
    assertEquals("Placements in diagrams (1)", asked.get(0).groups().get(1).heading());
    assertEquals(List.of("Billing"), asked.get(0).groups().get(1).shownLines());
  }

  /** If the user gives up, the editor deletes nothing and nothing changes in the model. */
  @Test
  void refusedDeletionChangesNothing() throws Exception {
    placedClasses();
    host.askBeforeDeleting(warning -> false);
    String before = diagram.source.get();
    DiagramEditing editing = editingOf(before);

    editing.deleteSelected();

    assertNotNull(model.find("11111111"));
    assertEquals(1, model.relations().size());
    assertEquals(before, diagram.source.get());
    assertTrue(editing.source().contains("11111111"));
    assertFalse(model.canUndo() && diagram.source.get().isEmpty());
  }

  /** Hide takes the class and its relation out of this diagram only: the model and the other diagrams keep them. */
  @Test
  void hiddenClassStaysInModelAndOtherDiagrams() throws Exception {
    Diagram_LIMO other = placedClasses();
    String otherBefore = other.source.get();
    DiagramEditing editing = editingOf(host.source());

    editing.hide(editing.selectedClass());

    assertNotNull(model.find("11111111"));
    assertEquals(1, model.relations().size());
    assertFalse(diagram.source.get().contains("11111111"), diagram.source.get());
    assertFalse(diagram.source.get().contains("33333333"), diagram.source.get());
    assertTrue(diagram.source.get().contains("22222222"), diagram.source.get());
    assertEquals(otherBefore, other.source.get());
  }

  /** Hide takes a relation out of this diagram only: its classes stay here, and the model and other diagrams keep it. */
  @Test
  void hiddenRelationStaysInModelAndOtherDiagrams() throws Exception {
    Diagram_LIMO other = placedClasses();
    String otherBefore = other.source.get();
    DiagramEditing editing = editingOf(host.source());
    List<Point2D> line = editing.scene().relationLines.get(0).points();
    editing.selectAt(new Point2D.Double((line.get(0).getX() + line.get(1).getX()) / 2,
      (line.get(0).getY() + line.get(1).getY()) / 2));

    editing.hide(editing.selectedRelation());

    assertEquals(1, model.relations().size());
    assertFalse(diagram.source.get().contains("33333333"), diagram.source.get());
    assertTrue(diagram.source.get().contains("11111111"), diagram.source.get());
    assertTrue(diagram.source.get().contains("22222222"), diagram.source.get());
    assertEquals(otherBefore, other.source.get());
    assertFalse(host.source().contains("33333333"), host.source());
  }

  /** A relation which is deleted in the editor is deleted in the model. */
  @Test
  void deletedRelationLeavesModel() throws Exception {
    placedClasses();
    DiagramEditing editing = editingOf(host.source());
    List<Point2D> line = editing.scene().relationLines.get(0).points();
    editing.selectAt(new Point2D.Double((line.get(0).getX() + line.get(1).getX()) / 2,
      (line.get(0).getY() + line.get(1).getY()) / 2));

    editing.deleteSelected();

    assertTrue(model.relations().isEmpty());
    assertNotNull(model.find("11111111"));
    assertNotNull(model.find("22222222"));
  }

  /** Two classes A and B with a relation, placed in the diagram of the editor, and a second diagram with A alone.
   * @return the second diagram */
  private Diagram_LIMO placedClasses() {
    model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");
    model.createClassifier(model.root(), "22222222", ClassKind_V001.CLASS, "B");
    model.createRelation("33333333", RelationType_V001.ASSOCIATION, "11111111", "22222222");
    diagram.source.set("classdiagram {\n  class A (11111111) at(10, 60)\n  class B (22222222) at(200, 60)\n"
      + "  association (33333333) 11111111 -- 22222222\n}");
    return model.createDiagram(model.root(), ClassDiagramKind.KEYWORD, "Billing",
      "classdiagram {\n  class A (11111111) at(10, 60)\n  class B (22222222) at(200, 60)\n"
        + "  association (33333333) 11111111 -- 22222222\n}");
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
