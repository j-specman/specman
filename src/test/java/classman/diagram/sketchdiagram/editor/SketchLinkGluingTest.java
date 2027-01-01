package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.render.LinkArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The end of a line which is dragged onto a link is glued to it, like to a shape, and the drag shows the frame of the
 * link which it would glue to. */
class SketchLinkGluingTest {
  private static final double HIT = 4;
  private static final double HANDLE = 6;
  private static final String SOURCE = """
      sketchdiagram {
          link (c1c1c1c1) at(300, 100) <<classdiagram>> "classman://#bbbbbbbb,Kunden"
          line (a0a0a0a1) from (0, 130) to (50, 130)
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

  /** The middle of the name of the link, a little inside its left border: in the zone where a drop glues. */
  private static Point2D inZoneOf(LinkArea area) {
    return at(area.hull.get(1).getMinX() + 6, area.hull.get(1).getCenterY());
  }

  private void dragEnd(SketchDiagramEditing editing, Point2D to) {
    editing.press(at(20, 130), HIT, HANDLE);
    editing.endDrag();
    editing.press(at(50, 130), HIT, HANDLE);
    editing.dragTo(to);
    editing.endDrag();
  }

  /** An end which is dropped in the zone inside the border of a link is glued to the middle of the link, with no fixed
   * point, as in the other editors. */
  @Test
  void endDroppedInZoneGluesToMiddleOfLink() throws Exception {
    SketchDiagramEditing editing = open(SOURCE);

    dragEnd(editing, inZoneOf(editing.linkAreas().get(0)));

    assertTrue(lastSource().contains("to c1c1c1c1\n"), lastSource());
    assertFalse(lastSource().contains("@"), lastSource());
  }

  /** Deep inside the icon of the link the end stays free. */
  @Test
  void endDeepInsideLinkStaysFree() throws Exception {
    SketchDiagramEditing editing = open(SOURCE);
    LinkArea area = editing.linkAreas().get(0);
    Point2D middle = at(area.hull.get(0).getCenterX(), area.hull.get(0).getCenterY());

    dragEnd(editing, middle);

    assertTrue(lastSource().contains("to ("), lastSource());
  }

  /** While the end is in the zone the link gets the usual frame, which shows that a drop glues. */
  @Test
  void linkIsFramedWhileEndIsInZone() throws Exception {
    SketchDiagramEditing editing = open(SOURCE);
    editing.press(at(20, 130), HIT, HANDLE);
    editing.endDrag();
    editing.press(at(50, 130), HIT, HANDLE);

    editing.dragTo(inZoneOf(editing.linkAreas().get(0)));

    assertEquals(1, editing.selectionMarks().frames.size());
    assertEquals(editing.linkAreas().get(0).frame, editing.selectionMarks().frames.get(0));
  }

  /** A line glued to a link follows it when the link is moved, and stays glued. */
  @Test
  void gluedLineFollowsLink() throws Exception {
    SketchDiagramEditing editing = open(SOURCE);
    dragEnd(editing, inZoneOf(editing.linkAreas().get(0)));
    Point2D center = at(editing.linkAreas().get(0).frame.getCenterX(), editing.linkAreas().get(0).frame.getCenterY());

    editing.press(center, HIT, HANDLE);
    editing.dragTo(at(center.getX(), center.getY() + 100));
    editing.endDrag();

    assertTrue(lastSource().contains("to c1c1c1c1\n"), lastSource());
    assertTrue(lastSource().contains("at(300, 200)"), lastSource());
  }
}
