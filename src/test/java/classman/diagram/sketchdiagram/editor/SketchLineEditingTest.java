package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Drawing lines, dragging their points and putting waypoints in and out, without a window. */
class SketchLineEditingTest {
  private static final double HIT = 4;
  private static final double HANDLE = 6;
  private static final String EMPTY = "sketchdiagram (a1b2c3d4) {\n\n}";
  private static final String OPEN_LINE = """
      sketchdiagram {
          line (a0a0a0a1) from (0, 0) via (100, 50) to (200, 0)
      }""";
  private static final String TRIANGLE = """
      sketchdiagram {
          line (a0a0a0a1) from (0, 0) via (100, 0) (100, 100) to (0, 0)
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

  private void draw(SketchDiagramEditing editing, Point2D from, Point2D to) {
    editing.press(from, HIT, HANDLE);
    editing.dragTo(to);
    editing.endDrag();
  }

  /** A line is drawn with the tool: start and end are snapped to the grid, one operation, and the tool is put away. */
  @Test
  void toolDrawsLine() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.LINE);

    draw(editing, at(52, 48), at(152, 40));

    assertTrue(lastSource().contains("from (56, 48) to (160, 40)"), lastSource());
    assertTrue(lastSource().contains("grid=8"), lastSource());
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isToolArmed());
    assertTrue(editing.hasSelection());
  }

  /** The end of a drawn line inclines to the coordinates of its start, so horizontal lines are easy. */
  @Test
  void drawnLineInclinesToHorizontal() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.LINE);

    draw(editing, at(50, 50), at(150, 53));

    assertTrue(lastSource().contains("from (48, 48) to (152, 48)"), lastSource());
  }

  /** The arrow tool gives the line an arrowhead at its end. */
  @Test
  void arrowToolDrawsArrow() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.ARROW);

    draw(editing, at(50, 50), at(150, 50));

    assertTrue(lastSource().contains("arrows(end)"), lastSource());
  }

  /** A click with the tool draws nothing, and leaves no grid behind. */
  @Test
  void clickWithToolDrawsNothing() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.LINE);

    editing.press(at(50, 50), HIT, HANDLE);
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertNull(editing.grid());
    assertFalse(editing.hasSelection());
  }

  /** Esc while a line is drawn takes it back. */
  @Test
  void escapeStopsDrawing() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.toggleTool(SketchTool.LINE);

    editing.press(at(50, 50), HIT, HANDLE);
    editing.dragTo(at(150, 50));
    assertTrue(editing.cancelDrag());
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertFalse(editing.hasSelection());
  }

  /** A waypoint is dragged by its handle, and inclines to the coordinates of its neighbors. */
  @Test
  void waypointIsDragged() throws Exception {
    SketchDiagramEditing editing = open(OPEN_LINE);
    editing.press(at(50, 25), HIT, HANDLE);
    editing.endDrag();

    draw(editing, at(100, 50), at(197, 80));

    assertTrue(lastSource().contains("via (200, 80)"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** Esc puts the dragged point back. */
  @Test
  void escapePutsPointBack() throws Exception {
    SketchDiagramEditing editing = open(OPEN_LINE);
    editing.press(at(50, 25), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(100, 50), HIT, HANDLE);
    editing.dragTo(at(120, 90));
    assertTrue(editing.cancelDrag());
    editing.endDrag();

    assertEquals(0, host.reportedCount());
  }

  /** Dragging the end of a line with waypoints onto its start closes the line, which can then be filled. */
  @Test
  void endSnapsOntoStartAndClosesLine() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            line (a0a0a0a1) from (0, 0) via (100, 0) (100, 100) to (0, 50)
        }""");
    editing.press(at(100, 50), HIT, HANDLE);
    editing.endDrag();

    draw(editing, at(0, 50), at(3, 2));

    assertTrue(lastSource().contains("to (0, 0)"), lastSource());
  }

  /** The start and the end of a closed line are one point, which moves as a whole. */
  @Test
  void cornerOfClosedLineMovesBothEnds() throws Exception {
    SketchDiagramEditing editing = open(TRIANGLE);
    editing.press(at(100, 50), HIT, HANDLE);
    editing.endDrag();

    draw(editing, at(0, 0), at(-20, -30));

    assertTrue(lastSource().contains("from (-20, -30) via (100, 0) (100, 100) to (-20, -30)"), lastSource());
  }

  /** The end of a line which is glued to a shape has a handle at the border, like a free end. */
  @Test
  void gluedEndHasHandle() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b1b1b1b1) at(0, 0) size(100, 50)
            line (a0a0a0a1) from b1b1b1b1 to (300, 25)
        }""");
    editing.press(at(200, 25), HIT, HANDLE);
    editing.endDrag();

    assertTrue(editing.isOnLineHandle(at(100, 25), HANDLE));
    assertTrue(editing.isOnLineHandle(at(300, 25), HANDLE));
  }

  /** A double click on the path puts a waypoint there, a double click on the waypoint takes it out again. */
  @Test
  void doubleClickPutsWaypointInAndOut() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram { line (a0a0a0a1) from (0, 0) to (200, 0) }");

    assertTrue(editing.editWaypointAt(at(100, 2), HIT, HANDLE));
    assertTrue(lastSource().contains("via (100, 0)"), lastSource());
    assertEquals(1, host.reportedCount());

    assertTrue(editing.editWaypointAt(at(100, 0), HIT, HANDLE));
    assertFalse(lastSource().contains("via"), lastSource());
    assertEquals(2, host.reportedCount());
  }

  /** A closed line keeps its corners. */
  @Test
  void closedLineKeepsItsLastCorners() throws Exception {
    SketchDiagramEditing editing = open(TRIANGLE);
    editing.press(at(100, 50), HIT, HANDLE);
    editing.endDrag();

    assertTrue(editing.editWaypointAt(at(100, 0), HIT, HANDLE));

    assertEquals(0, host.reportedCount());
  }

  /** A selected closed line shows eight size handles around it besides its points, an open line none. */
  @Test
  void closedLineShowsSizeHandles() throws Exception {
    SketchDiagramEditing closed = open(TRIANGLE);
    closed.press(at(100, 50), HIT, HANDLE);
    closed.endDrag();

    assertEquals(8, closed.selectionMarks().squareHandles.size());
    assertEquals(4, closed.selectionMarks().handles.size());
    assertEquals(1, closed.selectionMarks().frames.size());

    SketchDiagramEditing openLine = open(OPEN_LINE);
    openLine.press(at(50, 25), HIT, HANDLE);
    openLine.endDrag();

    assertTrue(openLine.selectionMarks().squareHandles.isEmpty());
  }

  /** The bottom right handle scales the line from the top left corner, in one operation. */
  @Test
  void bottomRightHandleScalesClosedLine() throws Exception {
    SketchDiagramEditing editing = open(TRIANGLE);
    editing.press(at(100, 50), HIT, HANDLE);
    editing.endDrag();

    draw(editing, at(108, 108), at(208, 208));

    assertTrue(lastSource().contains("from (0, 0) via (200, 0) (200, 200) to (0, 0)"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** With Shift a corner handle scales the closed line in proportion: the larger wish of the mouse decides. */
  @Test
  void shiftScalesClosedLineInProportion() throws Exception {
    SketchDiagramEditing editing = open(TRIANGLE);
    editing.press(at(100, 50), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(108, 108), HIT, HANDLE);
    editing.dragTo(at(208, 158), true);
    editing.endDrag();

    assertTrue(lastSource().contains("from (0, 0) via (200, 0) (200, 200) to (0, 0)"), lastSource());
  }

  /** The top left handle moves the top left corner and keeps the opposite one, the points scale in between. */
  @Test
  void topLeftHandleKeepsTheOppositeCornerOfClosedLine() throws Exception {
    SketchDiagramEditing editing = open(TRIANGLE);
    editing.press(at(100, 50), HIT, HANDLE);
    editing.endDrag();

    draw(editing, at(-8, -8), at(42, 42));

    assertTrue(lastSource().contains("from (50, 50) via (100, 50) (100, 100) to (50, 50)"), lastSource());
  }

  /** A closed line doesn't shrink to nothing or turn over. */
  @Test
  void closedLineStopsAtMinimumSize() throws Exception {
    SketchDiagramEditing editing = open(TRIANGLE);
    editing.press(at(100, 50), HIT, HANDLE);
    editing.endDrag();

    draw(editing, at(108, 108), at(-50, -50));

    assertTrue(lastSource().contains("from (0, 0) via (10, 0) (10, 10) to (0, 0)"), lastSource());
  }

  /** A size handle stands outside the line, so the corner point on the border of the frame can still be dragged. */
  @Test
  void cornerPointOfClosedLineStaysDraggable() throws Exception {
    SketchDiagramEditing editing = open(TRIANGLE);
    editing.press(at(100, 50), HIT, HANDLE);
    editing.endDrag();

    assertTrue(editing.isOnLineHandle(at(100, 100), HANDLE));
    assertNull(editing.handleAt(at(100, 100), HANDLE));
  }

  /** A double click which is not on a line is left to what else it does, like editing a text. */
  @Test
  void doubleClickOnShapeIsNotForLines() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram { box (b1b1b1b1) at(0, 0) size(100, 50) }");

    assertFalse(editing.editWaypointAt(at(50, 25), HIT, HANDLE));
  }
}
