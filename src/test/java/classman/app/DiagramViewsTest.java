package classman.app;

import classman.diagram.kind.SketchDiagramKind;
import classman.diagram.kind.SequenceDiagramKind;
import classman.diagram.kind.ClassDiagramKind;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import classman.diagram.common.editor.EditorViewPort;
import classman.model.live.Diagram_LIMO;
import classman.model.live.io.LiveModelLoader;
import classman.model.live.io.LiveModelSaver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The area of the open diagrams stays quiet while one diagram is open and gets tabs with the second one. */
class DiagramViewsTest {
  private static final String SOURCE = "classdiagram \"%s\" (%s) {\n    class Customer (04de91aa) at(20, 20)\n}";

  private ClassmanModel_LIMO model;
  private Diagram_LIMO overview;
  private Diagram_LIMO details;
  private DiagramViews views;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    overview = model.createDiagram(model.root(), ClassDiagramKind.KEYWORD, "Overview", SOURCE.formatted("Overview", "aaaaaaaa"));
    details = model.createDiagram(model.root(), ClassDiagramKind.KEYWORD, "Details", SOURCE.formatted("Details", "bbbbbbbb"));
    views = new DiagramViews();
    views.showModel(model);
  }

  /** There are tabs as long as a diagram is open, even if it is the only one, which can be closed like the others. */
  @Test
  void tabsForEveryDiagram() {
    assertFalse(views.isShowingTabs());

    views.open(overview);
    assertTrue(views.isShowingTabs());

    views.open(details);
    assertTrue(views.isShowingTabs());
    assertEquals(2, views.openCount());

    views.close(views.viewOf(details));
    assertTrue(views.isShowingTabs());
    assertEquals(1, views.openCount());

    views.close(views.viewOf(overview));
    assertFalse(views.isShowingTabs());
    assertEquals(0, views.openCount());
  }

  /** A diagram which is open already is shown, not opened a second time. */
  @Test
  void openTwice() {
    views.open(overview);
    views.open(overview);

    assertEquals(1, views.openCount());
  }

  /** A diagram which is deleted from the model is closed. */
  @Test
  void deletedDiagramCloses() {
    views.open(overview);
    views.open(details);

    model.remove(details);

    assertEquals(1, views.openCount());
    assertTrue(views.isShowingTabs());
  }

  /** The diagrams of the model which was shown before are not open any more. */
  @Test
  void anotherModelClosesAll() {
    views.open(overview);

    views.showModel(new ClassmanModel_LIMO("Other", new Random(4)));

    assertEquals(0, views.openCount());
  }

  /** A diagram which is open already comes to the front when an element is shown in it, one which is not is opened. */
  @Test
  void showElementOpensOrFronts() {
    Classifier_LIMO customer = model.createClassifier(model.root(), "04de91aa", ClassKind_V001.CLASS, "Customer");
    views.open(overview);
    views.open(details);
    assertEquals(details.id(), views.shownDiagramId());

    views.show(overview, customer);

    assertEquals(overview.id(), views.shownDiagramId());
    assertEquals(2, views.openCount());
  }

  /** Every form of diagram is shown with its editor. */
  @Test
  void everyFormOfDiagramGetsEditor() {
    Diagram_LIMO sequence = model.createDiagram(model.root(), SequenceDiagramKind.KEYWORD, "Flow",
      "sequencediagram \"Flow\" (cccccccc) {\n}");
    Diagram_LIMO sketch = model.createDiagram(model.root(), SketchDiagramKind.KEYWORD, "Idea", "sketchdiagram {\n}");

    views.open(overview);
    views.open(sequence);
    views.open(sketch);

    assertTrue(views.viewOf(overview) instanceof ClassDiagramEditorView);
    assertTrue(views.viewOf(sequence) instanceof SequenceDiagramEditorView);
    assertTrue(views.viewOf(sketch) instanceof SketchDiagramEditorView);
  }

  /** A sketch diagram which the editor refuses is shown as a picture, like the other forms. */
  @Test
  void brokenSketchDiagramIsPicture() {
    Diagram_LIMO broken = model.createDiagram(model.root(), SketchDiagramKind.KEYWORD, "Broken", "sketchdiagram {");

    views.open(broken);

    assertTrue(views.viewOf(broken) instanceof PictureDiagramView);
  }

  /** A class diagram which the editor refuses is shown as a picture, which tells what is wrong. */
  @Test
  void brokenClassDiagramIsPicture() {
    Diagram_LIMO broken = model.createDiagram(model.root(), ClassDiagramKind.KEYWORD, "Broken", "classdiagram {");

    views.open(broken);

    assertTrue(views.viewOf(broken) instanceof PictureDiagramView);
  }

  /** A model which is read again keeps the views, the tab which was shown and the zoom, and moves them to the diagrams
   * of the new model. */
  @Test
  void reloadKeepsViews() throws Exception {
    views.open(overview);
    views.open(details);
    DiagramView overviewView = views.viewOf(overview);
    overviewView.showViewPort(new EditorViewPort(150, new Point(0, 0)));

    ClassmanModel_LIMO reloaded = reloadedCopy();
    views.reloadModel(reloaded);

    Diagram_LIMO newOverview = reloaded.find(overview.id(), Diagram_LIMO.class);
    assertSame(overviewView, views.viewOf(newOverview));
    assertEquals(2, views.openCount());
    assertTrue(views.isShowingTabs());
    assertEquals(details.id(), views.shownDiagramId());
    assertEquals(150, overviewView.viewPort().zoomPercent);
  }

  /** A diagram which the reloaded model doesn't have any more is closed. */
  @Test
  void reloadClosesVanishedDiagram() throws Exception {
    views.open(overview);
    views.open(details);

    ClassmanModel_LIMO reloaded = reloadedCopy();
    reloaded.remove(reloaded.find(details.id(), Diagram_LIMO.class));
    views.reloadModel(reloaded);

    assertEquals(1, views.openCount());
    assertTrue(views.isShowingTabs());
  }

  /** A picture of a source which the editor refused gets the editor when the new model has a source it can edit. */
  @Test
  void reloadGivesEditorToRepairedSource() throws Exception {
    Diagram_LIMO broken = model.createDiagram(model.root(), ClassDiagramKind.KEYWORD, "Broken", "classdiagram {");
    views.open(broken);
    assertTrue(views.viewOf(broken) instanceof PictureDiagramView);

    ClassmanModel_LIMO reloaded = reloadedCopy();
    Diagram_LIMO repaired = reloaded.find(broken.id(), Diagram_LIMO.class);
    repaired.source.set(SOURCE.formatted("Broken", "dddddddd"));
    views.reloadModel(reloaded);

    assertTrue(views.viewOf(repaired) instanceof ClassDiagramEditorView);
  }

  /** An editor whose diagram has become unreadable becomes a picture. */
  @Test
  void reloadGivesPictureToBrokenSource() throws Exception {
    views.open(overview);

    ClassmanModel_LIMO reloaded = reloadedCopy();
    Diagram_LIMO broken = reloaded.find(overview.id(), Diagram_LIMO.class);
    broken.source.set("classdiagram {");
    views.reloadModel(reloaded);

    assertTrue(views.viewOf(broken) instanceof PictureDiagramView);
  }

  private ClassmanModel_LIMO reloadedCopy() throws Exception {
    return LiveModelLoader.loadText(LiveModelSaver.saveText(model));
  }
}
