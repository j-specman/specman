package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.OperandArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The guard of an operand can be dragged to another place in the box of its operand, and given back to the layout. */
class SequenceGuardMovingTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final double ROUNDING = 6;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(300)\n"
    + "  fragment (fffffff1) y=150 alt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=120 \"one\" {\n      message (aaaaaaa1) 11111111 -> 22222222 \"in1\"\n    }\n"
    + "    operand (00000002) height=120 \"two\" {\n      message (aaaaaaa2) 11111111 -> 22222222 \"in2\"\n    }\n  }\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private final SequenceDiagramEditing editing = newEditing();

  private SequenceDiagramEditing newEditing() {
    try {
      return new SequenceDiagramEditing(SOURCE, host);
    }
    catch (SequenceDiagramParseException cannotHappen) {
      throw new IllegalStateException(cannotHappen);
    }
  }

  private SequenceDiagramModel_V001 parsed() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private OperandArea secondOperand() throws SequenceDiagramParseException {
    FragmentArea area = host.renderer().laidOut(parsed()).fragmentAreas.get(0);
    return area.operands.get(1);
  }

  private Point2D centerOfGuard() throws SequenceDiagramParseException {
    Rectangle2D guard = secondOperand().guardArea;
    return new Point2D.Double(guard.getCenterX(), guard.getCenterY());
  }

  /** Presses on the guard of the second operand, drags by the distance and lets go. */
  private void drag(double dx, double dy) throws SequenceDiagramParseException {
    Point2D press = centerOfGuard();
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX() + dx, press.getY() + dy));
    editing.endDrag();
  }

  /** The guard follows the mouse, the grip on the text stays, and the place is kept relative to the box. */
  @Test
  void guardFollowsTheMouse() throws SequenceDiagramParseException {
    Rectangle2D before = secondOperand().guardArea;

    drag(60, 25);

    Rectangle2D after = secondOperand().guardArea;
    assertEquals(before.getX() + 60, after.getX(), ROUNDING);
    assertEquals(before.getY() + 25, after.getY(), ROUNDING);
    assertNotNull(parsed().fragments().get(0).operands.get(1).guardPlace);
    assertNull(parsed().fragments().get(0).operands.get(0).guardPlace);
    assertTrue(editing.source().contains("at("));
    assertEquals(1, host.reportedCount());
  }

  /** The press on the guard of a fragment which is not selected selects it, so that one gesture is enough. */
  @Test
  void pressSelectsTheFragment() throws SequenceDiagramParseException {
    drag(30, 0);

    assertSame(editing.selectedFragment(), editing.model().fragments().get(0));
  }

  /** The text stays inside of the box of its operand wherever the mouse goes. */
  @Test
  void guardStaysInsideOfItsOperand() throws SequenceDiagramParseException {
    drag(2000, 2000);

    OperandArea operand = secondOperand();
    assertTrue(operand.box.contains(operand.guardArea.getMinX(), operand.guardArea.getMinY()));
    assertTrue(operand.guardArea.getMaxX() <= operand.box.getMaxX());
    assertTrue(operand.guardArea.getMaxY() <= operand.box.getMaxY() + 1);
  }

  /** A click on the guard changes nothing. */
  @Test
  void clickChangesNothing() throws SequenceDiagramParseException {
    drag(0, 0);

    assertNull(parsed().fragments().get(0).operands.get(1).guardPlace);
    assertEquals(0, host.reportedCount());
  }

  /** Esc puts the guard back. */
  @Test
  void cancelPutsTheGuardBack() throws SequenceDiagramParseException {
    Point2D press = centerOfGuard();
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX() + 50, press.getY() + 20));

    editing.cancelDrag();

    assertEquals(SOURCE, editing.source());
    assertEquals(0, host.reportedCount());
  }

  /** Moving the guard is no change which a change set tracks. */
  @Test
  void movingIsNotTracked() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";

    drag(40, 10);

    OperandModel_V001 operand = parsed().fragments().get(0).operands.get(1);
    assertNull(operand.change);
    assertNull(operand.guardChange);
  }

  /** The layout takes the guard back: it stands in the corner of the operand again. */
  @Test
  void resetGivesTheGuardBack() throws SequenceDiagramParseException {
    Rectangle2D before = secondOperand().guardArea;
    drag(60, 25);

    editing.resetGuardPlace(editing.model().fragments().get(0).operands.get(1));

    assertEquals(before.getX(), secondOperand().guardArea.getX(), 1);
    assertEquals(before.getY(), secondOperand().guardArea.getY(), 1);
    assertTrue(!editing.hasFixedGuardPlace(editing.model().fragments().get(0).operands.get(1)));
  }

  /** The guard is edited where it stands now, and not in the row where it used to be. */
  @Test
  void editedWhereItStands() throws SequenceDiagramParseException {
    drag(40, 40);
    OperandArea operand = secondOperand();

    FragmentTextTarget atGuard = editing.editableFragmentTextAt(
      new Point2D.Double(operand.guardTextArea.getCenterX(), operand.guardTextArea.getCenterY()));
    FragmentTextTarget atOldPlace = editing.editableFragmentTextAt(
      new Point2D.Double(operand.box.x + 3, operand.box.y + 3));

    assertNotNull(atGuard);
    assertEquals("two", atGuard.operand.guard);
    assertNull(atOldPlace);
  }
}
