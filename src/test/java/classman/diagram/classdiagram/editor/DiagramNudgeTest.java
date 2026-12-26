package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.classdiagram.render.SceneElementArea;
import classman.diagram.common.model.v001.PositionModel_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The arrow keys move the selected box, or the selected group, by single units, with the rules of dragging. */
class DiagramNudgeTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String THREE = "classdiagram {\n  class Book (04de91aa) at(10, 20)\n"
    + "  class Page (11111111) at(300, 20)\n  class Cover (22222222) at(10, 400)\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  /** A box moves by a unit with a key, by the distance of the key in each direction, one operation each. */
  @Test
  void boxMovesByOneUnit() throws Exception {
    DiagramEditing editing = new DiagramEditing(THREE, host);
    select(editing, "Book");

    editing.nudgeSelected(1, 0);
    editing.nudgeSelected(0, 10);

    assertEquals(11, positionOf(editing, "Book").x);
    assertEquals(30, positionOf(editing, "Book").y);
    assertEquals(300, positionOf(editing, "Page").x);
    assertEquals(2, host.reportedSources.size());
    assertEquals("Book", editing.selectedClass().name);
  }

  /** A box stops at the left and upper edge of the diagram. */
  @Test
  void boxStopsAtTheCorner() throws Exception {
    DiagramEditing editing = new DiagramEditing(THREE, host);
    select(editing, "Book");

    editing.nudgeSelected(-10, -30);

    assertEquals(0, positionOf(editing, "Book").x);
    assertEquals(0, positionOf(editing, "Book").y);
  }

  /** All boxes of a group move together by a key, and the group stays selected. */
  @Test
  void groupMovesTogether() throws Exception {
    DiagramEditing editing = new DiagramEditing(THREE, host);
    pullBand(editing, 0, 0, 700, 250);

    editing.nudgeSelected(5, -1);

    assertEquals(15, positionOf(editing, "Book").x);
    assertEquals(19, positionOf(editing, "Book").y);
    assertEquals(305, positionOf(editing, "Page").x);
    assertEquals(19, positionOf(editing, "Page").y);
    assertEquals(10, positionOf(editing, "Cover").x);
    assertEquals(2, editing.selectedBoxes().size());
  }

  /** Without a selection, or with a drag running, the keys move nothing, which leaves them to the scroll pane. */
  @Test
  void nothingSelectedNothingMoves() throws Exception {
    DiagramEditing editing = new DiagramEditing(THREE, host);

    assertFalse(editing.canNudge());
    select(editing, "Book");
    assertTrue(editing.canNudge());
    editing.startDrag(centerOf(editing, "Book"), TOLERANCE);
    editing.dragTo(new Point2D.Double(100, 100));

    assertFalse(editing.canNudge());
  }

  private static void select(DiagramEditing editing, String className) {
    editing.selectAt(centerOf(editing, className), TOLERANCE);
  }

  private static void pullBand(DiagramEditing editing, double x1, double y1, double x2, double y2) {
    Point2D press = new Point2D.Double(x1, y1);
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.startRubberBand(press);
    editing.dragTo(new Point2D.Double(x2, y2));
    editing.endDrag();
  }

  private static Point2D centerOf(DiagramEditing editing, String className) {
    Rectangle2D area = editing.scene().elementAreas.stream()
      .filter((SceneElementArea candidate) -> candidate.element instanceof ClassModel_V001 box
        && box.name.equals(className))
      .findFirst().orElseThrow().area;
    return new Point2D.Double(area.getCenterX(), area.getCenterY());
  }

  private static PositionModel_V001 positionOf(DiagramEditing editing, String className)
    throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source()).classes().stream()
      .filter(box -> box.name.equals(className)).findFirst().orElseThrow().position;
  }
}
