package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A line from a link has no handle at its start: where it leaves the link is always worked out, so the user can't fix
 * it. The waypoints and the end of the line are handles as for any anchor line. */
class ClassLinkAnchorTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String DIAGRAM = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n"
    + "  link (c1c1c1c1) at(300, 300) <<sequencediagram>> \"classman://#bbbbbbbb,Konto eroeffnen\"\n"
    + "  anchor c1c1c1c1 -- 04de91aa route (200, 200)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  private DiagramEditing selectedLine() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(DIAGRAM, host);
    List<Point2D> points = editing.scene().attachLines.get(0).points();
    editing.selectAt(new Point2D.Double((points.get(1).getX() + points.get(2).getX()) / 2,
      (points.get(1).getY() + points.get(2).getY()) / 2), TOLERANCE);
    return editing;
  }

  /** The start of the line is no handle, the waypoint and the end are. */
  @Test
  void noHandleAtTheStart() throws ClassDiagramParseException {
    DiagramEditing editing = selectedLine();
    List<Point2D> points = editing.selectedHandles();

    assertEquals(-1, editing.handleIndexAt(points.get(0), TOLERANCE));
    assertEquals(1, editing.handleIndexAt(points.get(1), TOLERANCE));
    assertEquals(2, editing.handleIndexAt(points.get(2), TOLERANCE));
  }

  /** The handles which are drawn are those which can be dragged: not the start. */
  @Test
  void startIsNotDrawnAsHandle() throws ClassDiagramParseException {
    DiagramEditing editing = selectedLine();

    assertEquals(2, editing.selectionMarks().handles.size());
  }

  /** A press on the start of the line, where the link is, drags nothing of the line. */
  @Test
  void pressOnTheStartKeepsTheLine() throws ClassDiagramParseException {
    DiagramEditing editing = selectedLine();
    String before = editing.source();
    Point2D start = editing.selectedHandles().get(0);

    editing.startDrag(start, TOLERANCE);
    editing.dragTo(new Point2D.Double(start.getX() + 20, start.getY() + 20));
    editing.endDrag();

    assertEquals(before, editing.source());
  }
}
