package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dragging the bottom of a fragment box makes it higher or lower, with the last operand taking the difference (rule 22 of
 * the editor specification). */
class SequenceFragmentHeightTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n  lifeline C (33333333) at(380)\n"
    + "  fragment (fffffff1) y=200 alt covers 22222222 33333333 {\n"
    + "    operand (00000001) \"x\" {\n      message (aaaaaaa2) 22222222 -> 33333333 \"in\"\n    }\n"
    + "    operand (00000002) height=150 \"y\" {\n    }\n  }\n"
    + "  message (aaaaaaa3) y=600 11111111 -> 22222222 \"last\"\n}";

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

  private SequenceDiagramLayout layout() throws SequenceDiagramParseException {
    return host.renderer().laidOut(parsed());
  }

  private FragmentArea area() throws SequenceDiagramParseException {
    return layout().fragmentAreas.get(0);
  }

  private double arrowY(String text) throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parsed();
    MessageModel_V001 message = model.messages().stream().filter(candidate -> text.equals(candidate.text))
      .findFirst().orElseThrow();
    return host.renderer().laidOut(model).areaOf(message).arrowY;
  }

  /** Presses on the bottom edge, drags by the distance (positive is down) and lets go. */
  private void drag(double distance) throws SequenceDiagramParseException {
    FragmentArea area = area();
    Point2D press = new Point2D.Double(area.box.getCenterX(), area.box.getMaxY());
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX(), press.getY() + distance));
    editing.endDrag();
  }

  /** Down into free room: the bottom follows the mouse, and what is below stays where it is. */
  @Test
  void growsIntoFreeRoom() throws SequenceDiagramParseException {
    double bottomBefore = area().box.getMaxY();

    drag(60);

    assertEquals(bottomBefore + 60, area().box.getMaxY(), 1);
    assertEquals(600, arrowY("last"), 1);
    assertEquals(1, host.reportedCount());
  }

  /** Down over what follows: it moves down together, behind the box, and keeps its place in the order. */
  @Test
  void growsOverFollower() throws SequenceDiagramParseException {
    drag(500);

    assertTrue(arrowY("last") > area().box.getMaxY());
    assertEquals("last", parsed().messages().get(1).text);
  }

  /** Up: the bottom follows the mouse while the last operand is higher than its content needs, what follows stays. */
  @Test
  void shrinksAndFollowersStay() throws SequenceDiagramParseException {
    double bottomBefore = area().box.getMaxY();

    drag(-40);

    assertEquals(bottomBefore - 40, area().box.getMaxY(), 1);
    assertEquals(600, arrowY("last"), 1);
  }

  /** Up as far as the mouse goes: the bottom stops where the content ends, and the operand has no height of its own. */
  @Test
  void shrinkStopsAtContent() throws SequenceDiagramParseException {
    drag(-400);

    FragmentArea area = area();
    assertTrue(area.box.getMaxY() > arrowY("in"));
    assertTrue(area.operands.get(1).box.height >= 1);
    assertNull(parsed().fragments().get(0).operands.get(1).height);
    assertEquals(600, arrowY("last"), 1);
  }

  /** A click on the bottom edge changes nothing. */
  @Test
  void clickChangesNothing() throws SequenceDiagramParseException {
    drag(0);

    assertEquals(0, host.reportedCount());
  }

  /** Esc puts the height back. */
  @Test
  void cancelPutsHeightBack() throws SequenceDiagramParseException {
    FragmentArea area = area();
    double bottomBefore = area.box.getMaxY();
    Point2D press = new Point2D.Double(area.box.getCenterX(), area.box.getMaxY());
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX(), press.getY() + 80));

    editing.cancelDrag();

    assertEquals(bottomBefore, area().box.getMaxY(), 1);
    assertEquals(0, host.reportedCount());
    assertEquals(150, parsed().fragments().get(0).operands.get(1).height);
  }
}
