package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Gluing the ends of lines to shapes by dragging, sliding along the border and releasing, without a window. */
class SketchLineGluingTest {
  private static final double HIT = 4;
  private static final double HANDLE = 6;
  /** The box is 100 wide and 60 high, its border 320 long: 75 percent is the middle of its left side. */
  private static final String FREE_END = """
      sketchdiagram {
          box (b0b0b0b1) at(100, 100) size(100, 60)
          line (a0a0a0a1) from (0, 130) to (50, 130)
      }""";
  private static final String GLUED_END = """
      sketchdiagram {
          box (b0b0b0b1) at(100, 100) size(100, 60)
          line (a0a0a0a1) from (0, 130) to b0b0b0b1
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

  /** Selects the line by a click on it, then drags its end handle from one place to another. */
  private void dragEnd(SketchDiagramEditing editing, Point2D handle, Point2D to) {
    editing.press(at(20, 130), HIT, HANDLE);
    editing.endDrag();
    editing.press(handle, HIT, HANDLE);
    editing.dragTo(to);
    editing.endDrag();
  }

  /** An end which is dropped in the narrow zone inside the border of a box is glued there, at a percent of the border. */
  @Test
  void endDroppedInZoneGluesAtPercent() throws Exception {
    SketchDiagramEditing editing = open(FREE_END);

    dragEnd(editing, at(50, 130), at(106, 130));

    assertTrue(lastSource().contains("to b0b0b0b1@75%"), lastSource());
  }

  /** The zone ends 11 units inside the border, tolerance 6 as in these tests: 3 for the border and 8 for the zone. */
  @Test
  void zoneHasItsLimits() throws Exception {
    SketchDiagramEditing inside = open(FREE_END);
    dragEnd(inside, at(50, 130), at(111, 130));
    assertTrue(lastSource().contains("to b0b0b0b1@"), lastSource());

    SketchDiagramEditing beyond = open(FREE_END);
    dragEnd(beyond, at(50, 130), at(112, 130));
    assertTrue(lastSource().contains("to (112, 130)"), lastSource());
  }

  /** Deep inside a shape the end stays free, so a line can lie on a big background box. */
  @Test
  void endDeepInsideShapeStaysFree() throws Exception {
    SketchDiagramEditing editing = open(FREE_END);

    dragEnd(editing, at(50, 130), at(150, 130));

    assertTrue(lastSource().contains("to (150, 130)"), lastSource());
  }

  /** While the end is in the zone the shape gets the usual frame, which shows that a drop glues; it goes when the end
   * leaves the zone, towards the border or deeper into the shape, and when the mouse is released. */
  @Test
  void shapeIsFramedWhileEndIsInZone() throws Exception {
    SketchDiagramEditing editing = open(FREE_END);
    editing.press(at(20, 130), HIT, HANDLE);
    editing.endDrag();
    editing.press(at(50, 130), HIT, HANDLE);
    assertEquals(0, editing.selectionMarks().frames.size());

    editing.dragTo(at(106, 130));
    assertEquals(1, editing.selectionMarks().frames.size());
    assertTrue(editing.selectionMarks().frames.get(0).contains(at(150, 130)));

    editing.dragTo(at(150, 130));
    assertEquals(0, editing.selectionMarks().frames.size());
    editing.dragTo(at(102, 130));
    assertEquals(0, editing.selectionMarks().frames.size());
    editing.dragTo(at(106, 130));
    editing.endDrag();
    assertEquals(0, editing.selectionMarks().frames.size());
  }

  /** The line then ends at the border, where the percent says. */
  @Test
  void gluedEndStandsAtBorder() throws Exception {
    SketchDiagramEditing editing = open(FREE_END);

    dragEnd(editing, at(50, 130), at(106, 130));

    assertEquals(at(100, 130), editing.selectionMarks().handles.get(1));
  }

  /** An end which is led only to the border of a shape, not into it, stays free: the line points at the shape. */
  @Test
  void endAtBorderStaysFree() throws Exception {
    SketchDiagramEditing editing = open(FREE_END);

    dragEnd(editing, at(50, 130), at(103, 130));

    assertTrue(lastSource().contains("to (103, 130)"), lastSource());
  }

  /** A glued end is slid along the border by its handle and keeps its place as a percent of the circumference. */
  @Test
  void gluedEndSlidesAlongBorder() throws Exception {
    SketchDiagramEditing editing = open(GLUED_END);

    dragEnd(editing, at(100, 130), at(103, 150));

    assertTrue(lastSource().contains("to b0b0b0b1@69%"), lastSource());
  }

  /** A slid end goes round the corner with the mouse. */
  @Test
  void glueSlidesAroundCorner() throws Exception {
    SketchDiagramEditing editing = open(GLUED_END);

    dragEnd(editing, at(100, 130), at(150, 97));

    assertTrue(lastSource().contains("to b0b0b0b1@0%") || lastSource().contains("to b0b0b0b1@100%"),
      lastSource());
  }

  /** A glued end which is led deep into its shape is released, as a free end stays free there. */
  @Test
  void gluedEndLedDeepIntoShapeIsFree() throws Exception {
    SketchDiagramEditing editing = open(GLUED_END);

    dragEnd(editing, at(100, 130), at(150, 130));

    assertTrue(lastSource().contains("to (150, 130)"), lastSource());
  }

  /** An end which is dragged far out of its shape is free again, where the mouse is. */
  @Test
  void endDraggedAwayIsFree() throws Exception {
    SketchDiagramEditing editing = open(GLUED_END);

    dragEnd(editing, at(100, 130), at(60, 130));

    assertTrue(lastSource().contains("to (60, 130)"), lastSource());
  }

  /** A slight movement of the mouse at the border doesn't turn the middle of the shape into a fixed point. */
  @Test
  void slightMovementKeepsMiddle() throws Exception {
    SketchDiagramEditing editing = open(GLUED_END);

    dragEnd(editing, at(100, 130), at(101, 131));

    assertEquals(0, host.reportedCount());
  }

  /** Esc during the drag puts the glued end back. */
  @Test
  void escapeKeepsGlue() throws Exception {
    SketchDiagramEditing editing = open(GLUED_END);

    editing.press(at(20, 130), HIT, HANDLE);
    editing.endDrag();
    editing.press(at(100, 130), HIT, HANDLE);
    editing.dragTo(at(60, 130));
    assertTrue(editing.cancelDrag());
    editing.endDrag();

    assertEquals(0, host.reportedCount());
  }

  /** The topmost of two shapes under the end is the one it is glued to. */
  @Test
  void topmostShapeWins() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b0b0b0b1) at(100, 100) size(100, 60)
            box (b0b0b0b2) at(120, 110) size(40, 40)
            line (a0a0a0a1) from (0, 130) to (50, 130)
        }""");

    dragEnd(editing, at(50, 130), at(126, 130));

    assertTrue(lastSource().contains("to b0b0b0b2@"), lastSource());
  }

  /** A line drawn with the tool into a box ends glued to it. */
  @Test
  void drawnLineGluesToBox() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram {\n    box (b0b0b0b1) at(100, 100) size(100, 60)\n}");
    editing.toggleTool(SketchTool.ARROW);

    editing.press(at(20, 130), HIT, HANDLE);
    editing.dragTo(at(106, 130));
    editing.endDrag();

    assertTrue(lastSource().contains("to b0b0b0b1@75%"), lastSource());
  }

  /** A shape without an ID gets one when an end is glued to it. */
  @Test
  void shapeWithoutIdGetsOne() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box at(100, 100) size(100, 60)
            line (a0a0a0a1) from (0, 130) to (50, 130)
        }""");

    dragEnd(editing, at(50, 130), at(106, 130));

    assertTrue(lastSource().matches("(?s).*box \\(([0-9a-f]{8})\\).*to \\1.*"), lastSource());
  }

  /** A shape which was given an ID for a drag which is put back has none again. */
  @Test
  void escapeTakesGivenIdBack() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box at(100, 100) size(100, 60)
            line (a0a0a0a1) from (0, 130) to (50, 130)
        }""");

    editing.press(at(20, 130), HIT, HANDLE);
    editing.endDrag();
    editing.press(at(50, 130), HIT, HANDLE);
    editing.dragTo(at(106, 130));
    editing.cancelDrag();
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    editing.press(at(150, 130), HIT, HANDLE);
    editing.endDrag();
    assertEquals(0, host.reportedCount());
  }
}
