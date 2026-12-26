package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dragging a fragment by its pentagon moves the box with everything inside of it, only up and down (rule 21 of the
 * editor specification). */
class SequenceFragmentMovingTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n  lifeline C (33333333) at(380)\n"
    + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"first\"\n"
    + "  fragment (fffffff1) y=200 alt covers 22222222 33333333 {\n"
    + "    operand (00000001) height=150 \"x\" {\n      message (aaaaaaa2) 22222222 -> 33333333 \"in\"\n    }\n  }\n"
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

  private double arrowY(String text) throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parsed();
    MessageModel_V001 message = model.messages().stream().filter(candidate -> text.equals(candidate.text))
      .findFirst().orElseThrow();
    return host.renderer().laidOut(model).areaOf(message).arrowY;
  }

  /** Presses on the pentagon, drags by the distance (positive is down) and lets go. */
  private void drag(double distance) throws SequenceDiagramParseException {
    FragmentArea area = layout().fragmentAreas.get(0);
    Point2D press = new Point2D.Double(area.pentagon.getCenterX() + 5, area.pentagon.getCenterY());
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX(), press.getY() + distance));
    editing.endDrag();
  }

  /** Down: the box and what is inside of it move by the distance, what is below stays where there is room. */
  @Test
  void downMovesBoxAndContent() throws SequenceDiagramParseException {
    double boxBefore = layout().fragmentAreas.get(0).box.y;
    double inBefore = arrowY("in");
    double lastBefore = arrowY("last");

    drag(60);

    assertEquals(boxBefore + 60, layout().fragmentAreas.get(0).box.y, 1);
    assertEquals(inBefore + 60, arrowY("in"), 1);
    assertEquals(lastBefore, arrowY("last"), 1);
    assertEquals(1, host.reportedCount());
  }

  /** Down far enough to need the room of what follows: it moves down together, and stays behind the fragment. */
  @Test
  void downPushesFollower() throws SequenceDiagramParseException {
    double lastBefore = arrowY("last");

    drag(400);

    FragmentArea area = layout().fragmentAreas.get(0);
    assertTrue(arrowY("last") > lastBefore);
    assertTrue(arrowY("last") > area.box.getMaxY());
    List<String> order = parsed().messages().stream().map(message -> message.text).toList();
    assertEquals(List.of("first", "in", "last"), order);
  }

  /** Up: the fragment stops below the message above it, though the mouse goes on. */
  @Test
  void upStopsAtMessageAbove() throws SequenceDiagramParseException {
    double firstArrow = arrowY("first");
    double inBefore = arrowY("in");
    double boxBefore = layout().fragmentAreas.get(0).box.y;

    drag(-500);

    FragmentArea area = layout().fragmentAreas.get(0);
    assertTrue(area.box.y > firstArrow, "The box stays below the message above");
    assertTrue(area.box.y < boxBefore);
    assertEquals(inBefore - (boxBefore - area.box.y), arrowY("in"), 1);
    assertEquals(600, arrowY("last"), 1);
  }

  /** A message inside which has a y of its own moves by the same distance. */
  @Test
  void contentWithYMovesAlong() throws SequenceDiagramParseException {
    String withY = SOURCE.replace("(aaaaaaa2) 22222222", "(aaaaaaa2) y=260 22222222");
    RecordingSequenceEditorHost otherHost = new RecordingSequenceEditorHost(withY);
    SequenceDiagramEditing other = new SequenceDiagramEditing(withY, otherHost);
    FragmentArea area = otherHost.renderer().laidOut(new SequenceDiagramParser_V001().parse(withY)).fragmentAreas.get(0);
    Point2D press = new Point2D.Double(area.pentagon.getCenterX() + 5, area.pentagon.getCenterY());

    other.selectAt(press, TOLERANCE);
    other.startDrag(press, TOLERANCE);
    other.dragTo(new Point2D.Double(press.getX(), press.getY() + 40));
    other.endDrag();

    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(other.source());
    MessageModel_V001 inside = model.messages().stream().filter(message -> "in".equals(message.text)).findFirst()
      .orElseThrow();
    assertEquals(300, inside.y);
  }

  /** A click on the pentagon moves nothing and reports nothing. */
  @Test
  void clickChangesNothing() throws SequenceDiagramParseException {
    drag(0);

    assertEquals(0, host.reportedCount());
  }

  /** Esc while dragging puts the fragment back. */
  @Test
  void cancelPutsFragmentBack() throws SequenceDiagramParseException {
    FragmentArea area = layout().fragmentAreas.get(0);
    double boxBefore = area.box.y;
    Point2D press = new Point2D.Double(area.pentagon.getCenterX() + 5, area.pentagon.getCenterY());
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX(), press.getY() + 80));

    editing.cancelDrag();

    assertEquals(boxBefore, layout().fragmentAreas.get(0).box.y, 1);
    assertEquals(0, host.reportedCount());
    FragmentModel_V001 fragment = parsed().fragments().get(0);
    assertEquals(200, fragment.y);
  }
}
