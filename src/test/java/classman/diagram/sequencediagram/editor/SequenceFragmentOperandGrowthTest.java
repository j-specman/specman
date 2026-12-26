package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A message which is pulled through the operands of a fragment makes none of them bigger while the mouse is in the box:
 * it waits higher, and goes out when the mouse is past the bottom of the box. */
class SequenceFragmentOperandGrowthTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n  lifeline C (33333333) at(380)\n"
    + "  fragment (fffffff1) y=150 alt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=150 \"x\" {\n      message (aaaaaaa1) 11111111 -> 22222222 \"reserve\"\n    }\n"
    + "    operand (00000002) height=120 \"y\" {\n    }\n  }\n"
    + "  message (aaaaaaa3) y=700 11111111 -> 22222222 \"after\"\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private static SequenceDiagramModel_V001 parse(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(source);
  }

  private SequenceDiagramLayout laidOut(String source) throws SequenceDiagramParseException {
    return host.renderer().laidOut(parse(source));
  }

  /** Presses on the arrow of "reserve" in a fresh editor, drags it in steps to the y and lets go.
   * @return the diagram as it is after that */
  private String dragReserveTo(double targetY) throws SequenceDiagramParseException {
    RecordingSequenceEditorHost ownHost = new RecordingSequenceEditorHost(SOURCE);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, ownHost);
    MessageArea area = laidOut(SOURCE).messageAreas.stream().filter(a -> "reserve".equals(a.message.text)).findFirst()
      .orElseThrow();
    Point2D pressed = new Point2D.Double(area.fromX + 0.2 * (area.toX - area.fromX), area.arrowY);
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    for (int step = 1; step <= 12; step++) {
      double y = pressed.getY() + (targetY - pressed.getY()) * step / 12;
      editing.dragTo(new Point2D.Double(pressed.getX(), y));
    }
    editing.endDrag();
    return editing.source();
  }

  /** The mouse is at the bottom of the lower operand: the message is in it, and neither operand nor box has grown. */
  @Test
  void lowerOperandDoesNotGrowWhileTheMouseIsInIt() throws SequenceDiagramParseException {
    FragmentArea before = laidOut(SOURCE).fragmentAreas.get(0);

    String after = dragReserveTo(before.operands.get(1).box.getMaxY() - 2);

    FragmentArea during = laidOut(after).fragmentAreas.get(0);
    assertEquals(before.operands.get(0).box.height, during.operands.get(0).box.height, 1);
    assertEquals(before.operands.get(1).box.height, during.operands.get(1).box.height, 1);
    assertEquals(before.box.height, during.box.height, 1);
  }

  /** The same with the mouse at every height on the way down through the lower operand. */
  @Test
  void noHeightOfTheMouseGrowsTheBox() throws SequenceDiagramParseException {
    FragmentArea before = laidOut(SOURCE).fragmentAreas.get(0);
    double bottom = before.operands.get(1).box.getMaxY();

    for (double y = before.operands.get(1).box.y + 5; y < bottom; y += 7) {
      FragmentArea during = laidOut(dragReserveTo(y)).fragmentAreas.get(0);
      assertEquals(before.box.height, during.box.height, 1, "at y=" + y);
    }
  }

  /** Far enough past the bottom for the message to fit with its text, it is out of the fragment, which has the height it
   * had. */
  @Test
  void pastTheBottomTheMessageIsOut() throws SequenceDiagramParseException {
    FragmentArea before = laidOut(SOURCE).fragmentAreas.get(0);

    String after = dragReserveTo(before.box.getMaxY() + 60);

    FragmentModel_V001 fragment = parse(after).fragments().get(0);
    assertTrue(fragment.operands.stream().allMatch(operand -> operand.events.stream()
      .noneMatch(event -> event instanceof MessageModel_V001)));
    assertEquals(before.box.height, laidOut(after).fragmentAreas.get(0).box.height, 1);
  }
}
