package classman.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The editing of a sketch diagram without a window: what the mouse and the keys do to the source. */
class SketchDiagramEditingTest {
  private static final double HIT = 4;
  private static final String EMPTY = "sketchdiagram (a1b2c3d4) {\n\n}";
  private static final String TWO_SHAPES = """
      sketchdiagram {
          grid=10
          box (b1b1b1b1) at(40, 30) size(120, 60)
          ellipse (e1e1e1e1) at(240, 30) size(80, 60)
          line (a0a0a0a1) from b1b1b1b1 to e1e1e1e1
      }""";

  private RecordingSketchEditorHost host;

  private SketchDiagramEditing open(String source) throws Exception {
    host = new RecordingSketchEditorHost(source);
    return new SketchDiagramEditing(source, host, new Random(1));
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  /** The first box in an empty diagram brings the grid, lands on it, has an ID and a size, and is one undo step. */
  @Test
  void firstBoxGivesTheDiagramAGrid() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);

    editing.createBox(47, 33);

    assertTrue(lastSource().contains("grid=10"), lastSource());
    assertTrue(lastSource().matches("(?s).*box \\([0-9a-f]{8}\\) at\\(50, 30\\) size\\(100, 60\\).*"), lastSource());
    assertEquals(1, host.reportedCount());
    assertTrue(editing.hasSelection());
  }

  /** A diagram which has elements but no grid is not given one, and nothing snaps in it. */
  @Test
  void diagramWithoutGridKeepsNone() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram { box at(0, 0) size(20, 20) }");

    editing.createEllipse(47, 33);

    assertFalse(lastSource().contains("grid"), lastSource());
    assertTrue(lastSource().contains("at(47, 33)"), lastSource());
  }

  /** The topmost element at the point is selected, nothing there takes the selection away. */
  @Test
  void pressSelectsTheElementBelowTheMouse() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(280, 60), HIT);
    assertEquals(1, editing.selectionMarks().frames.size());
    assertEquals(240, editing.selectionMarks().frames.get(0).getX(), 0.001);

    editing.press(at(500, 500), HIT);
    assertFalse(editing.hasSelection());
  }

  /** A line is hit near its path, not far from it. */
  @Test
  void lineIsHitNearItsPath() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(200, 60), HIT);
    assertTrue(editing.hasSelection());

    editing.press(at(200, 80), HIT);
    assertFalse(editing.hasSelection());
  }

  /** An element in a group selects the group, which is as large as all its members. */
  @Test
  void memberSelectsItsGroup() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            group (9f9f9f9f) {
                box at(0, 0) size(50, 50)
                box at(100, 0) size(50, 50)
            }
        }""");

    editing.press(at(10, 10), HIT);

    assertEquals(150, editing.selectionMarks().frames.get(0).getWidth(), 0.001);
  }

  /** Dragging moves the selection so that its corner lands on the grid, and the end of the drag is one undo step. */
  @Test
  void dragMovesOnTheGrid() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT);
    editing.dragTo(at(77, 63));
    editing.endDrag();

    assertTrue(lastSource().contains("box (b1b1b1b1) at(70, 50)"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** A glued line follows the shape which is moved. */
  @Test
  void gluedLineFollowsItsShape() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    double before = editing.scene().width;

    editing.press(at(280, 60), HIT);
    editing.dragTo(at(480, 60));
    editing.endDrag();

    assertTrue(editing.scene().width > before);
    assertTrue(lastSource().contains("ellipse (e1e1e1e1) at(440, 30)"), lastSource());
  }

  /** A press which doesn't move anything reports nothing. */
  @Test
  void clickWithoutMovingReportsNothing() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT);
    editing.dragTo(at(51, 41));
    editing.endDrag();

    assertEquals(0, host.reportedCount());
  }

  /** Esc during a drag puts everything back. */
  @Test
  void cancelPutsTheElementBack() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT);
    editing.dragTo(at(150, 140));
    assertTrue(editing.cancelDrag());
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertEquals(40, editing.selectionMarks().frames.get(0).getX(), 0.001);
    assertFalse(editing.cancelDrag());
  }

  /** Deleting a shape takes the lines glued to it along. */
  @Test
  void deletingAShapeDeletesItsLines() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT);
    editing.endDrag();
    editing.deleteSelected();

    assertFalse(lastSource().contains("box"), lastSource());
    assertFalse(lastSource().contains("line"), lastSource());
    assertTrue(lastSource().contains("ellipse"), lastSource());
    assertFalse(editing.hasSelection());
  }

  /** A group without members is gone, and a closed line takes the lines glued to it along. */
  @Test
  void deletingLeavesNoEmptyGroupAndNoDanglingGlue() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b1b1b1b1) at(0, 100) size(50, 50)
            group (9f9f9f9f) {
                line (c1c1c1c1) from (0, 0) via (50, 0) (25, 40) to (0, 0)
            }
            line from b1b1b1b1 to c1c1c1c1
        }""");

    editing.press(at(25, 10), HIT);
    editing.deleteSelected();

    assertFalse(lastSource().contains("group"), lastSource());
    assertFalse(lastSource().contains("c1c1c1c1"), lastSource());
    assertTrue(lastSource().contains("box"), lastSource());
  }

  /** Ctrl+A selects everything of the top level. */
  @Test
  void selectAllTakesEveryElement() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.selectAllElements();

    assertEquals(3, editing.selectionMarks().frames.size());
  }

  /** An arrow key moves by the step whatever the grid is, as an operation of its own. */
  @Test
  void nudgeMovesByOnePixel() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT);
    editing.endDrag();
    assertTrue(editing.canNudge(1, 0));
    editing.nudgeSelected(1, 0);

    assertTrue(lastSource().contains("box (b1b1b1b1) at(41, 30)"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** Undo takes back the operation and redo does it again. */
  @Test
  void undoAndRedo() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.createBox(50, 30);
    String withBox = editing.source();

    editing.undo();
    assertEquals(EMPTY, editing.source());
    assertFalse(editing.hasSelection());

    editing.redo();
    assertEquals(withBox, editing.source());
  }
}
