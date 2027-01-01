package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A free box is moved, resized and given another radius with the mouse or the keys, without touching anything else in
 * the diagram. */
class SeqBoxDragTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String BILLING = "box (b0000001) at(300, 150) size(400, 300) radius=12 \"Billing\"";
  private static final String SHIPPING = "box (b0000002) at(600, 400) size(400, 300) \"Shipping\"";
  private static final String LIFELINES = "  lifeline A (11111111) at(100)\n  lifeline B (22222222)\n"
    + "  message 11111111 -> 22222222 \"go\"\n";
  private static final String SOURCE = "sequencediagram {\n  " + BILLING + "\n  " + SHIPPING + "\n" + LIFELINES + "}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  /** Pressing on the border and dragging moves the box by the distance of the mouse, as one operation. */
  @Test
  void borderDragMoves() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    drag(editing, at(300, 200), at(330, 190));

    BoxModel_V001 box = billing(editing);
    assertEquals(330, box.x);
    assertEquals(140, box.y);
    assertEquals(1, host.reportedCount());
  }

  /** Moving a box leaves the lifelines and the message where they are. */
  @Test
  void otherPartsStay() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    String before = withoutBoxes(new SequenceDiagramSerializer_V001().serialize(parsed(editing)));

    drag(editing, at(300, 200), at(400, 500));

    assertEquals(before, withoutBoxes(editing.source()));
    assertEquals(1, host.reportedCount());
  }

  /** The selection frame follows the box while it is dragged. */
  @Test
  void frameFollowsDrag() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(at(300, 200), TOLERANCE);
    editing.startDrag(at(300, 200), TOLERANCE);

    editing.dragTo(at(310, 300));

    assertEquals(310, editing.selectionMarks().frames.get(0).getX());
  }

  /** A press without a move changes nothing and reports nothing. */
  @Test
  void clickOnlySelects() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    editing.selectAt(at(300, 200), TOLERANCE);
    editing.startDrag(at(300, 200), TOLERANCE);
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertTrue(editing.hasSelection());
  }

  /** Cancelling puts the box back. */
  @Test
  void cancelRestoresPlace() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(at(300, 200), TOLERANCE);
    editing.startDrag(at(300, 200), TOLERANCE);
    editing.dragTo(at(350, 340));

    assertTrue(editing.cancelDrag());

    assertEquals(300, billing(editing).x);
    assertEquals(150, billing(editing).y);
    assertEquals(0, host.reportedCount());
  }

  /** The handle at the right middle changes the width only. */
  @Test
  void eastHandleChangesWidth() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(at(300, 200), TOLERANCE);

    drag(editing, at(700, 300), at(760, 360));

    assertEquals(460, billing(editing).width);
    assertEquals(300, billing(editing).height);
  }

  /** The handle at the bottom right corner changes width and height, and the top left corner stays. */
  @Test
  void cornerHandleChangesBoth() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(at(300, 200), TOLERANCE);

    drag(editing, at(700, 450), at(740, 500));

    assertEquals(440, billing(editing).width);
    assertEquals(350, billing(editing).height);
    assertEquals(300, billing(editing).x);
    assertEquals(150, billing(editing).y);
  }

  /** The handle of the radius changes the radius of the corners. */
  @Test
  void radiusHandleChangesRadius() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(at(300, 200), TOLERANCE);
    Point2D handle = editing.selectionMarks().handles.get(0);

    drag(editing, handle, new Point2D.Double(handle.getX() + 10, handle.getY()));

    assertEquals(22, billing(editing).radius);
  }

  /** Arrow keys move the selected box by the distance, in both directions, as one operation. */
  @Test
  void keysNudge() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(at(300, 200), TOLERANCE);

    assertTrue(editing.canNudge(5, 7));
    editing.nudgeSelected(5, 7);

    assertEquals(305, billing(editing).x);
    assertEquals(157, billing(editing).y);
    assertEquals(1, host.reportedCount());
  }

  /** Two boxes which are selected together are moved together, by the same distance. */
  @Test
  void groupMovesTogether() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(at(300, 200), TOLERANCE);
    editing.pressWithCtrl(at(1000, 550), TOLERANCE);

    editing.startDrag(at(300, 200), TOLERANCE);
    editing.dragTo(at(320, 230));
    editing.endDrag();

    SequenceDiagramModel_V001 model = parsed(editing);
    assertEquals(List.of(320, 620), model.freeBoxes().stream().map(box -> box.x).toList());
    assertEquals(List.of(180, 430), model.freeBoxes().stream().map(box -> box.y).toList());
    assertEquals(1, host.reportedCount());
  }

  /** A group of a box and a lifeline can't be moved, and nothing is reported when the mouse drags it. */
  @Test
  void mixedGroupStays() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(at(300, 200), TOLERANCE);
    editing.pressWithCtrl(at(100, 5), TOLERANCE);

    assertFalse(editing.canNudge(1, 1));
    editing.startDrag(at(300, 200), TOLERANCE);
    editing.dragTo(at(320, 230));
    editing.endDrag();

    assertEquals(0, host.reportedCount());
  }

  private static String withoutBoxes(String source) {
    return source.lines().filter(line -> !line.contains("box (")).collect(Collectors.joining("\n"));
  }

  private static void drag(SequenceDiagramEditing editing, Point2D from, Point2D to) {
    editing.selectAt(from, TOLERANCE);
    editing.startDrag(from, TOLERANCE);
    editing.dragTo(to);
    editing.endDrag();
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private static BoxModel_V001 billing(SequenceDiagramEditing editing) {
    return editing.model().freeBoxes().get(0);
  }

  private static SequenceDiagramModel_V001 parsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }
}
