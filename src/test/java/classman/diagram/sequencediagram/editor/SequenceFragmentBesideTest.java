package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A message which is beside a fragment, because it does not reach under its box, may stand at the height of the box, and
 * a fragment which is pulled up may go before such a message in the time. */
class SequenceFragmentBesideTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String LIFELINES = "  lifeline Customer (11111111) at(60)\n  lifeline Shop (22222222) at(280)\n"
    + "  lifeline Stock (33333333) at(500)\n  lifeline Billing (44444444) at(720)\n";
  private static final String FRAGMENT = "  fragment (f0000001) y=370 alt covers 33333333 {\n"
    + "    operand (0f000001) height=150 \"x\" {\n    }\n    operand (0f000002) \"else\" {\n    }\n  }\n";
  private static final String BESIDE = "sequencediagram {\n" + LIFELINES
    + "  message (a0000001) y=138 11111111 -> 22222222 \"place order\"\n"
    + "  message (a0000002) y=195 22222222 -> 33333333 \"reserve\"\n"
    + "  return (a0000003) y=335 22222222 -> 11111111 \"ok\"\n" + FRAGMENT + "}";
  private static final String UNDER = "sequencediagram {\n" + LIFELINES
    + "  message (a0000001) y=138 11111111 -> 22222222 \"place order\"\n"
    + "  message (a0000002) y=195 22222222 -> 33333333 \"reserve\"\n"
    + "  return (a0000003) y=335 33333333 -> 11111111 \"ok\"\n" + FRAGMENT + "}";
  private static final String FRAGMENT_THEN_MESSAGE = "sequencediagram {\n" + LIFELINES
    + "  fragment (f0000001) y=170 alt covers 33333333 {\n"
    + "    operand (0f000001) height=300 \"x\" {\n    }\n  }\n"
    + "  message (a0000001) y=250 11111111 -> 22222222 \"beside\"\n"
    + "  message (a0000002) y=260 33333333 -> 44444444 \"under\"\n}";

  private static SequenceDiagramModel_V001 parse(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(source);
  }

  private static double arrowY(SequenceDiagramLayout layout, String text) {
    return layout.messageAreas.stream().filter(area -> text.equals(area.message.text)).findFirst().orElseThrow()
      .arrowY;
  }

  /** Presses on the pentagon, drags by the distance (positive is down) and lets go.
   * @return the source afterwards */
  private String drag(String source, double distance) throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, host);
    FragmentArea area = host.renderer().laidOut(parse(source)).fragmentAreas.get(0);
    Point2D press = new Point2D.Double(area.pentagon.getCenterX() + 5, area.pentagon.getCenterY());
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX(), press.getY() + distance));
    editing.endDrag();
    return editing.source();
  }

  /** Presses on the arrow of the message, drags it by the distance (positive is down) in steps and lets go.
   * @return the source afterwards */
  private String dragMessage(String source, String text, double distance) throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, host);
    MessageArea area = host.renderer().laidOut(parse(source)).messageAreas.stream()
      .filter(candidate -> text.equals(candidate.message.text)).findFirst().orElseThrow();
    Point2D pressed = new Point2D.Double(area.fromX + 0.2 * (area.toX - area.fromX), area.arrowY);
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    for (int step = 1; step <= 12; step++) {
      editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + distance * step / 12));
    }
    editing.endDrag();
    return editing.source();
  }

  private SequenceDiagramLayout laidOut(String source) throws SequenceDiagramParseException {
    return new RecordingSequenceEditorHost(source).renderer().laidOut(parse(source));
  }

  /** A message after a fragment in the source which does not reach under the box stands at its y, beside the box; one which
   * does reach under it stands below it. */
  @Test
  void messageBesideTheBoxStandsAtItsHeight() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = laidOut(FRAGMENT_THEN_MESSAGE);

    assertEquals(250, arrowY(layout, "beside"), 1);
    assertTrue(arrowY(layout, "under") > layout.fragmentAreas.get(0).box.getMaxY());
  }

  /** The fragment is pulled up above the height of a message which has no lifeline in common with it: the message stays
   * where it is, and keeps its place in the source, as the whole box has not passed it (beside rule of the geometry). */
  @Test
  void fragmentPassesMessageBesideIt() throws SequenceDiagramParseException {
    SequenceDiagramLayout before = laidOut(BESIDE);
    double okBefore = arrowY(before, "ok");

    String after = drag(BESIDE, -(before.fragmentAreas.get(0).box.y - okBefore + 40));

    SequenceDiagramLayout layout = laidOut(after);
    assertTrue(layout.fragmentAreas.get(0).box.y < okBefore - 20, "The box is above the message");
    assertEquals(okBefore, arrowY(layout, "ok"), 1);
    List<String> order = parse(after).timeline().stream()
      .map(event -> event instanceof MessageModel_V001 message ? message.text : "?").toList();
    assertEquals(List.of("place order", "reserve", "ok"), order);
    SequenceDiagramModel_V001 model = parse(after);
    assertTrue(model.elements.indexOf(model.fragments().get(0)) > model.elements.indexOf(model.messages().get(2)),
      "The message stays before the fragment: the whole box has not passed it");
  }

  /** The fragment follows the mouse from the first unit up, it does not stick to the height of the message which it is
   * about to pass. */
  @Test
  void fragmentDoesNotStickToTheHeightOfTheMessageBesideIt() throws SequenceDiagramParseException {
    SequenceDiagramLayout before = laidOut(BESIDE);
    double boxBefore = before.fragmentAreas.get(0).box.y;

    for (double distance : new double[] {5, 15, 30}) {
      SequenceDiagramLayout layout = laidOut(drag(BESIDE, -distance));
      assertEquals(boxBefore - distance, layout.fragmentAreas.get(0).box.y, 1, "by " + distance);
      assertEquals(arrowY(before, "ok"), arrowY(layout, "ok"), 1);
    }
  }

  /** A message before the fragment which does not reach under its box is pulled down: it goes on beside the box, at the
   * height of the mouse, and does not push the fragment, nor does it stop at the top of it. */
  @Test
  void messagePassesTheFragmentBesideIt() throws SequenceDiagramParseException {
    SequenceDiagramLayout before = laidOut(BESIDE);
    double okBefore = arrowY(before, "ok");
    double boxBefore = before.fragmentAreas.get(0).box.y;

    for (double distance : new double[] {30, 100, 200, 600}) {
      String after = dragMessage(BESIDE, "ok", distance);

      SequenceDiagramLayout layout = laidOut(after);
      assertEquals(okBefore + distance, arrowY(layout, "ok"), 1, "by " + distance);
      assertEquals(boxBefore, layout.fragmentAreas.get(0).box.y, 1, "by " + distance);
    }
  }

  /** And back: a message after the fragment which is pulled up beside it goes up at the height of the mouse. */
  @Test
  void messagePassesTheFragmentUpwards() throws SequenceDiagramParseException {
    String below = dragMessage(BESIDE, "ok", 300);
    SequenceDiagramLayout lowered = laidOut(below);
    double lowY = arrowY(lowered, "ok");

    String back = dragMessage(below, "ok", -(lowY - 300));

    SequenceDiagramLayout layout = laidOut(back);
    assertEquals(300, arrowY(layout, "ok"), 1);
    assertEquals(lowered.fragmentAreas.get(0).box.y, layout.fragmentAreas.get(0).box.y, 1);
  }

  /** It stops below a message which it would touch, on the same lifeline. */
  @Test
  void fragmentStopsBelowMessageAtItsLifeline() throws SequenceDiagramParseException {
    SequenceDiagramLayout before = laidOut(UNDER);

    String after = drag(UNDER, -400);

    SequenceDiagramLayout layout = laidOut(after);
    assertTrue(layout.fragmentAreas.get(0).box.y > arrowY(layout, "ok"));
    assertEquals(arrowY(before, "ok"), arrowY(layout, "ok"), 1);
  }

  /** It stops below the message above which touches its lifeline, however far the mouse goes. */
  @Test
  void fragmentStopsBelowReserve() throws SequenceDiagramParseException {
    String after = drag(BESIDE, -500);

    SequenceDiagramLayout layout = laidOut(after);
    assertTrue(layout.fragmentAreas.get(0).box.y > arrowY(layout, "reserve"));
  }
}
