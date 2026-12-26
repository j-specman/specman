package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Putting a shape onto the diagram with its tool: a click or pulling it open, without a window. */
class SketchShapePlacementTest {
  private static final double HIT = 4;
  private static final double HANDLE = 6;
  private static final String EMPTY = "sketchdiagram (a1b2c3d4) {\n\n}";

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

  /** A click with the box tool puts a box of the usual size with its corner on the grid, and puts the tool away. */
  @Test
  void clickPutsBoxOfUsualSize() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.BOX);

    editing.press(at(52, 48), HIT, HANDLE);
    editing.endDrag();

    assertTrue(lastSource().contains("box (") && lastSource().contains("at(56, 48) size(96, 64)"), lastSource());
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isToolArmed());
    assertTrue(editing.hasSelection());
  }

  /** With the key for it held, the corner and the size come from the mouse as it is, off the grid. */
  @Test
  void placementWithoutGrid() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.BOX);

    editing.suspendGrid(true);
    editing.press(at(52, 48), HIT, HANDLE);
    editing.dragTo(at(183, 119));
    editing.endDrag();

    assertTrue(lastSource().contains("at(52, 48) size(131, 71)"), lastSource());
  }

  /** Pulling open gives the size, on the grid, from the corner where the mouse was pressed. */
  @Test
  void dragPullsOpenEllipse() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.ELLIPSE);

    editing.press(at(52, 48), HIT, HANDLE);
    editing.dragTo(at(182, 118));
    editing.endDrag();

    assertTrue(lastSource().contains("ellipse (") && lastSource().contains("at(56, 48) size(128, 72)"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** An empty shape is pulled open as small as it gets, which is far below the least width of a shape with text. */
  @Test
  void emptyShapeCanBePulledSmall() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.ELLIPSE);
    editing.suspendGrid(true);

    editing.press(at(100, 100), HIT, HANDLE);
    editing.dragTo(at(108, 108));
    editing.endDrag();

    assertTrue(lastSource().contains("at(100, 100) size(8, 8)"), lastSource());
  }

  /** The shape doesn't get narrower than the least width when the mouse goes up and left of the corner. */
  @Test
  void pulledShapeStopsAtLeastWidth() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.BOX);

    editing.press(at(100, 100), HIT, HANDLE);
    editing.dragTo(at(20, 20));
    editing.endDrag();

    assertTrue(lastSource().contains("at(104, 104) size(4, 4)"), lastSource());
  }

  /** The triangle is stretched to the rectangle which is pulled open. */
  @Test
  void dragPullsOpenTriangle() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.TRIANGLE);

    editing.press(at(50, 50), HIT, HANDLE);
    editing.dragTo(at(250, 150));
    editing.endDrag();

    assertTrue(lastSource().contains("from (148, 48) via (248, 152) (48, 152) to (148, 48)"), lastSource());
  }

  /** With Shift held while pulling open, an ellipse becomes a circle: both sides are as long as the longer wish. */
  @Test
  void shiftPullsOpenCircle() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.ELLIPSE);

    editing.press(at(52, 48), HIT, HANDLE);
    editing.dragTo(at(182, 118), true);
    editing.endDrag();

    assertTrue(lastSource().contains("at(56, 48) size(128, 128)"), lastSource());
  }

  /** Letting go of Shift in the middle of the drag gives the free size again. */
  @Test
  void releasingShiftFreesTheSize() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.BOX);

    editing.press(at(52, 48), HIT, HANDLE);
    editing.dragTo(at(182, 118), true);
    editing.dragTo(at(182, 118), false);
    editing.endDrag();

    assertTrue(lastSource().contains("at(56, 48) size(128, 72)"), lastSource());
  }

  /** Shift gives a triangle whose rectangle is a square. */
  @Test
  void shiftPullsOpenSquareTriangle() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.TRIANGLE);

    editing.press(at(50, 50), HIT, HANDLE);
    editing.dragTo(at(250, 150), true);
    editing.endDrag();

    assertTrue(lastSource().contains("from (148, 48) via (248, 248) (48, 248) to (148, 48)"), lastSource());
  }

  /** A click with the triangle tool puts a triangle of the usual size. */
  @Test
  void clickPutsTriangleOfUsualSize() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.TRIANGLE);

    editing.press(at(50, 50), HIT, HANDLE);
    editing.endDrag();

    assertTrue(lastSource().contains("from (96, 48) via (144, 120) (48, 120) to (96, 48)"), lastSource());
  }

  /** Nothing is on the diagram after the press, the shape shows up only when the mouse moves. */
  @Test
  void nothingShowsBeforeTheMouseMoves() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.BOX);

    editing.press(at(52, 48), HIT, HANDLE);

    assertFalse(editing.hasSelection());
    assertNull(editing.grid());
    assertEquals(0, editing.scene().elements.size());

    editing.dragTo(at(182, 118));

    assertTrue(editing.hasSelection());
    assertEquals(128, editing.selectionMarks().frames.get(0).getWidth(), 0.001);
  }

  /** Esc after the press and before any move leaves nothing behind, and the tool stays on. */
  @Test
  void escapeBeforeTheMouseMovesLeavesNothing() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.BOX);

    editing.press(at(50, 50), HIT, HANDLE);
    assertTrue(editing.cancelDrag());
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertNull(editing.grid());
    assertTrue(editing.isToolArmed());
  }

  /** Esc while the shape is pulled open takes it back, with the grid it brought, and the tool stays on. */
  @Test
  void escapeTakesPulledShapeBack() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.BOX);

    editing.press(at(50, 50), HIT, HANDLE);
    editing.dragTo(at(200, 200));
    assertTrue(editing.cancelDrag());
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertNull(editing.grid());
    assertFalse(editing.hasSelection());
    assertTrue(editing.isToolArmed());
  }

  /** The tool is used once: the next press selects as usual. */
  @Test
  void toolIsUsedOnce() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.BOX);
    editing.press(at(50, 50), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(500, 500), HIT, HANDLE);
    editing.endDrag();

    assertEquals(1, host.reportedCount());
    assertFalse(editing.hasSelection());
  }
}
