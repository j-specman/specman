package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import classman.diagram.sequencediagram.render.SequenceSettler;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dragging the line between two operands makes the upper operand higher or lower; what is below the line moves with it. */
class SequenceOperandResizeTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n  lifeline C (33333333) at(380)\n"
    + "  fragment (fffffff1) y=200 alt covers 22222222 33333333 {\n"
    + "    operand (00000001) height=150 \"x\" {\n      message (aaaaaaa1) 22222222 -> 33333333 \"in1\"\n    }\n"
    + "    operand (00000002) height=150 \"y\" {\n      message (aaaaaaa2) 22222222 -> 33333333 \"in2\"\n    }\n  }\n"
    + "  message (aaaaaaa3) y=700 11111111 -> 22222222 \"last\"\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private final SequenceDiagramEditing editing = newEditing();
  private final SequenceSettler settler = new SequenceSettler(diagram -> host.renderer().laidOut(diagram));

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

  private FragmentArea area() throws SequenceDiagramParseException {
    return host.renderer().laidOut(parsed()).fragmentAreas.get(0);
  }

  private double dividerY() throws SequenceDiagramParseException {
    return area().operands.get(0).box.getMaxY();
  }

  private double arrowY(String text) throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parsed();
    MessageModel_V001 message = model.messages().stream().filter(candidate -> text.equals(candidate.text))
      .findFirst().orElseThrow();
    return host.renderer().laidOut(model).areaOf(message).arrowY;
  }

  private Point2D pressOnDivider() throws SequenceDiagramParseException {
    FragmentArea area = area();
    Point2D press = new Point2D.Double(area.box.getCenterX(), dividerY());
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    return press;
  }

  /** Presses on the line between the operands, drags by the distance (positive is down) and lets go. */
  private void drag(double distance) throws SequenceDiagramParseException {
    Point2D press = pressOnDivider();
    editing.dragTo(new Point2D.Double(press.getX(), press.getY() + distance));
    editing.endDrag();
  }

  /** Down into free room: the line follows the mouse, the lower operand moves with it, what is below the box stays. */
  @Test
  void growsAndTheLowerOperandFollows() throws SequenceDiagramParseException {
    double dividerBefore = dividerY();
    double lowerBefore = arrowY("in2");
    double bottomBefore = area().box.getMaxY();

    drag(60);

    assertEquals(dividerBefore + 60, dividerY(), 1);
    assertEquals(lowerBefore + 60, arrowY("in2"), 1);
    assertEquals(bottomBefore + 60, area().box.getMaxY(), 1);
    assertEquals(700, arrowY("last"), 1);
    assertEquals(1, host.reportedCount());
  }

  /** Down over what follows the box: it moves down together, behind the box, and keeps its place in the order. */
  @Test
  void growsOverFollower() throws SequenceDiagramParseException {
    drag(600);

    assertTrue(arrowY("last") > area().box.getMaxY());
    assertEquals("last", parsed().messages().get(2).text);
  }

  /** Up: the line follows the mouse, the lower operand with its content moves up with it, what follows the box stays. */
  @Test
  void shrinksAndTheLowerOperandFollows() throws SequenceDiagramParseException {
    double dividerBefore = dividerY();
    double lowerBefore = arrowY("in2");
    double upperBefore = arrowY("in1");

    drag(-40);

    assertEquals(dividerBefore - 40, dividerY(), 1);
    assertEquals(lowerBefore - 40, arrowY("in2"), 1);
    assertEquals(upperBefore, arrowY("in1"), 1);
    assertEquals(700, arrowY("last"), 1);
  }

  /** Up as far as the mouse goes: the line stops below the last element of the operand, which then has no height of its
   * own, and the lower operand has moved exactly as far as the line. */
  @Test
  void shrinkStopsAtTheContent() throws SequenceDiagramParseException {
    double dividerBefore = dividerY();
    double lowerBefore = arrowY("in2");

    drag(-400);

    assertTrue(dividerY() > arrowY("in1"));
    assertTrue(dividerY() < dividerBefore);
    assertNull(parsed().fragments().get(0).operands.get(0).height);
    assertEquals(dividerBefore - dividerY(), lowerBefore - arrowY("in2"), 1);
    assertEquals(700, arrowY("last"), 1);
  }

  /** On the way the diagram is settled at every position and the lower operand keeps its distance to the line. */
  @Test
  void settledAtEveryPosition() throws SequenceDiagramParseException {
    Point2D press = pressOnDivider();
    double distanceBefore = arrowY("in2") - press.getY();

    for (int distance = -300; distance <= 500; distance += 20) {
      if (distance == 0) {
        continue;
      }
      editing.dragTo(new Point2D.Double(press.getX(), press.getY() + distance));
      assertTrue(settler.isSettled(editing.model()), "settled at " + distance);
      SequenceDiagramLayout layout = editing.layout();
      FragmentArea area = layout.fragmentAreas.get(0);
      double lower = layout.areaOf(editing.model().messages().get(1)).arrowY;
      assertEquals(distanceBefore, lower - area.operands.get(0).box.getMaxY(), 1, "distance at " + distance);
    }
    editing.cancelDrag();
  }

  /** A click on the line changes nothing. */
  @Test
  void clickChangesNothing() throws SequenceDiagramParseException {
    drag(0);

    assertEquals(0, host.reportedCount());
  }

  /** Esc puts everything back. */
  @Test
  void cancelPutsEverythingBack() throws SequenceDiagramParseException {
    Point2D press = pressOnDivider();
    editing.dragTo(new Point2D.Double(press.getX(), press.getY() + 80));

    editing.cancelDrag();

    assertEquals(0, host.reportedCount());
    assertEquals(150, parsed().fragments().get(0).operands.get(0).height);
    assertEquals(SOURCE, editing.source());
  }
}
