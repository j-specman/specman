package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A free box is moved, resized and given another radius with the mouse, without a grid and without touching
 * anything else in the diagram. */
class ClassBoxDragTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String BILLING = "box (b0000001) at(100, 50) size(400, 300) radius=12 \"Billing\"";
  private static final String BOOK = "class Book (04de91aa) at(480, 200)";
  private static final String SOURCE = "classdiagram {\n  " + BILLING + "\n  " + BOOK + "\n}";

  private final RecordingEditorHost host = new RecordingEditorHost();

  /** Pressing on the border and dragging moves the box by the distance of the mouse, as one operation. */
  @Test
  void borderDragMoves() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    drag(editing, at(100, 250), at(130, 240));

    BoxModel_V001 box = boxOf(editing);
    assertEquals(130, box.x);
    assertEquals(40, box.y);
    assertEquals(1, host.reportedSources.size());
    assertEquals(480, new ClassDiagramParser_V001().parse(editing.source()).classes().get(0).position.x);
  }

  /** The selection frame follows the box while it is dragged. */
  @Test
  void frameFollowsDrag() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(at(100, 250), TOLERANCE);
    editing.startDrag(at(100, 250), TOLERANCE);

    editing.dragTo(at(110, 250));

    assertEquals(110, editing.selectedArea().getX());
  }

  /** A press without a move changes nothing and reports nothing. */
  @Test
  void clickOnlySelects() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    editing.selectAt(at(100, 250), TOLERANCE);
    editing.startDrag(at(100, 250), TOLERANCE);
    editing.endDrag();

    assertTrue(host.reportedSources.isEmpty());
    assertTrue(editing.hasSelection());
  }

  /** Cancelling puts the box back. */
  @Test
  void cancelRestoresPlace() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(at(100, 250), TOLERANCE);
    editing.startDrag(at(100, 250), TOLERANCE);
    editing.dragTo(at(150, 300));

    assertTrue(editing.cancelDrag());

    assertEquals(100, editing.selectedArea().getX());
    assertEquals(50, editing.selectedArea().getY());
    assertTrue(host.reportedSources.isEmpty());
  }

  /** The handle at the right middle changes the width only. */
  @Test
  void eastHandleChangesWidth() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(at(100, 250), TOLERANCE);

    drag(editing, at(500, 200), at(560, 260));

    assertEquals(460, boxOf(editing).width);
    assertEquals(300, editing.selectedArea().getHeight());
  }

  /** The handle at the bottom right corner changes width and height, and the top left corner stays. */
  @Test
  void cornerHandleChangesBoth() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(at(100, 250), TOLERANCE);

    drag(editing, at(500, 350), at(540, 400));

    assertEquals(440, boxOf(editing).width);
    assertEquals(350, boxOf(editing).height);
    assertEquals(100, boxOf(editing).x);
    assertEquals(50, boxOf(editing).y);
  }

  /** The handle at the top left corner moves the corner, the opposite one stays. */
  @Test
  void northWestHandleKeepsOppositeCorner() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(at(100, 250), TOLERANCE);

    drag(editing, at(100, 50), at(80, 30));

    BoxModel_V001 box = boxOf(editing);
    assertEquals(80, box.x);
    assertEquals(30, box.y);
    assertEquals(420, box.width);
    assertEquals(320, box.height);
  }

  /** A box doesn't get narrower than the least width. */
  @Test
  void leastWidth() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(at(100, 250), TOLERANCE);

    drag(editing, at(500, 200), at(0, 200));

    assertTrue(boxOf(editing).width > 0);
  }

  /** The radius handle on the top edge sets the radius by the distance from the corner. */
  @Test
  void radiusHandleSetsRadius() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(at(100, 250), TOLERANCE);

    drag(editing, at(112, 50), at(140, 50));

    assertEquals(40, boxOf(editing).radius);
    assertEquals(400, boxOf(editing).width);
  }

  /** The radius doesn't grow beyond half of the shorter side. */
  @Test
  void radiusIsLimited() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(at(100, 250), TOLERANCE);

    drag(editing, at(112, 50), at(480, 50));

    assertEquals(150, boxOf(editing).radius);
  }

  /** A handle lies above a class which covers it: pressing there resizes the box instead of selecting the class. */
  @Test
  void handleWinsOverClass() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE.replace("at(480, 200)", "at(490, 190)"), host);
    editing.selectAt(at(100, 250), TOLERANCE);

    drag(editing, at(500, 200), at(520, 200));

    assertEquals(420, boxOf(editing).width);
    assertTrue(editing.selectedFreeBox() != null);
  }

  /** The handles are shown on the selected box only: the radius one round, the eight for the size square. */
  @Test
  void handlesAreMarked() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    assertTrue(editing.selectionMarks().squareHandles.isEmpty());

    editing.selectAt(at(100, 250), TOLERANCE);

    assertEquals(8, editing.selectionMarks().squareHandles.size());
    assertEquals(List.of(new Point2D.Double(112, 50)), editing.selectionMarks().handles);
  }

  /** The keys which nudge a selection move a free box by whole units. */
  @Test
  void nudgeMovesBox() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);
    editing.selectAt(at(100, 250), TOLERANCE);

    assertTrue(editing.canNudge());
    editing.nudgeSelected(1, -1);

    assertEquals(101, boxOf(editing).x);
    assertEquals(49, boxOf(editing).y);
    assertEquals(1, host.reportedSources.size());
  }

  /** Dragging a class which lies over a box leaves the box where it is. */
  @Test
  void classDragLeavesBox() throws ClassDiagramParseException {
    DiagramEditing editing = new DiagramEditing(SOURCE, host);

    drag(editing, at(490, 210), at(300, 260));

    BoxModel_V001 box = new ClassDiagramParser_V001().parse(editing.source()).freeBoxes().get(0);
    assertEquals(100, box.x);
    assertFalse(editing.source().contains("at(480, 200)"));
  }

  private static void drag(DiagramEditing editing, Point2D from, Point2D to) {
    editing.selectAt(from, TOLERANCE);
    editing.startDrag(from, TOLERANCE);
    editing.dragTo(to);
    editing.endDrag();
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private static BoxModel_V001 boxOf(DiagramEditing editing) throws ClassDiagramParseException {
    return new ClassDiagramParser_V001().parse(editing.source()).freeBoxes().get(0);
  }
}
