package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The y which a message or a destroy asks for: honored below the row which follows the event before, never above it. */
class SequenceEventPlaceLayoutTest {
  private static final String THREE_LIFELINES =
      "lifeline A (11111111)\nlifeline B (22222222)\nlifeline C (33333333)\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());

  private SequenceDiagramLayout laidOut(String elements) throws SequenceDiagramParseException {
    return layouter.laidOut(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  /** The row of a message without y, as the layout puts it directly below the one before. */
  private double naturalSecondArrowY() throws SequenceDiagramParseException {
    return laidOut(THREE_LIFELINES + "message 11111111 -> 22222222 \"one\"\nmessage 22222222 -> 33333333 \"two\"")
        .messageAreas.get(1).arrowY;
  }

  /** A message which asks for a y below its natural row stands there, and the next one follows below it as before. */
  @Test
  void messageAtItsY() throws Exception {
    String third = "\nmessage 33333333 -> 11111111 \"three\"";
    SequenceDiagramLayout natural = laidOut(THREE_LIFELINES + "message 11111111 -> 22222222 \"one\"\n"
        + "message 22222222 -> 33333333 \"two\"" + third);
    double naturalSecond = natural.messageAreas.get(1).arrowY;

    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "message 11111111 -> 22222222 \"one\"\n"
        + "message y=" + (int) (naturalSecond + 100) + " 22222222 -> 33333333 \"two\"" + third);

    assertEquals(naturalSecond + 100, layout.messageAreas.get(1).arrowY, 0.001);
    assertEquals(natural.messageAreas.get(2).arrowY + 100, layout.messageAreas.get(2).arrowY, 0.001);
  }

  /** The text of a message with a y moves down with its arrow. */
  @Test
  void textFollowsTheArrow() throws Exception {
    double natural = naturalSecondArrowY();

    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "message 11111111 -> 22222222 \"one\"\n"
        + "message y=" + (int) (natural + 100) + " 22222222 -> 33333333 \"two\"");

    assertEquals(naturalTextGap(), layout.messageAreas.get(1).arrowY - layout.messageAreas.get(1).textArea.getMaxY(),
        0.001);
  }

  /** The gap between the text and the arrow of a message without y. */
  private double naturalTextGap() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "message 11111111 -> 22222222 \"one\"");
    return layout.messageAreas.get(0).arrowY - layout.messageAreas.get(0).textArea.getMaxY();
  }

  /** A y above the row before is not followed: the order of the events is the time. A message over the same stretch as the
   * one before stands as high as it may, with its text just clear of that arrow, closer than a message without y would. */
  @Test
  void yAboveTheEventBeforeStopsAtTheArrowAbove() throws Exception {
    double natural = naturalSecondArrowY();

    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "message 11111111 -> 22222222 \"one\"\n"
        + "message y=1 11111111 -> 22222222 \"two\"");

    MessageArea first = layout.messageAreas.get(0);
    MessageArea second = layout.messageAreas.get(1);
    assertEquals(first.arrowY + SequenceDiagramStyle.ROW_CLEARANCE, second.textArea.y, 0.001);
    assertTrue(second.arrowY < natural);
  }

  /** A message over another stretch of the diagram, which only meets the one before at a lifeline, has nothing to keep
   * clear of: it stands as high as the time allows, at the height of the arrow before. */
  @Test
  void messageOverAnotherStretchStandsAtTheHeightOfTheOneBefore() throws Exception {
    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "message 11111111 -> 22222222 \"one\"\n"
        + "message y=1 22222222 -> 33333333 \"two\"");

    assertEquals(layout.messageAreas.get(0).arrowY, layout.messageAreas.get(1).arrowY, 0.001);
  }


  /** A message which the user has put close to the one before may stand that close: the text isn't pushed down as long as
   * it doesn't touch the arrow above. */
  @Test
  void userPlacedMessageMayStandCloserThanTheFlow() throws Exception {
    SequenceDiagramLayout flowing = laidOut(THREE_LIFELINES + "message 11111111 -> 22222222 \"one\"\n"
        + "message 22222222 -> 33333333 \"two\"");
    double tight = flowing.messageAreas.get(1).arrowY - 5;

    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "message 11111111 -> 22222222 \"one\"\n"
        + "message y=" + (int) Math.ceil(tight) + " 11111111 -> 22222222 \"two\"");

    assertEquals(Math.ceil(tight), layout.messageAreas.get(1).arrowY, 0.001);
  }

  /** A destroy at its y: the X and the end of the lifeline stand there, and the next message follows below. */
  @Test
  void destroyAtItsY() throws Exception {
    SequenceDiagramLayout natural = laidOut(THREE_LIFELINES + "message 11111111 -> 33333333\ndestroy 22222222");
    double naturalEnd = natural.lifelineAreas.get(1).lineBottom;

    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "message 11111111 -> 33333333\ndestroy y="
        + (int) (naturalEnd + 80) + " 22222222\nmessage 11111111 -> 33333333");

    assertEquals(naturalEnd + 80, layout.lifelineAreas.get(1).lineBottom, 0.001);
    assertTrue(layout.messageAreas.get(1).arrowY > naturalEnd + 80);
  }

  /** The create arrow at its y: the head of the constructed lifeline moves with it. */
  @Test
  void createAtItsY() throws Exception {
    SequenceDiagramLayout natural = laidOut(THREE_LIFELINES + "create 11111111 -> 22222222 \"new\"");
    double naturalArrowY = natural.messageAreas.get(0).arrowY;
    double naturalHeadTop = natural.lifelineAreas.get(1).head.y;

    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "create y=" + (int) (naturalArrowY + 60)
        + " 11111111 -> 22222222 \"new\"");

    assertEquals(naturalArrowY + 60, layout.messageAreas.get(0).arrowY, 0.001);
    assertEquals(naturalHeadTop + 60, layout.lifelineAreas.get(1).head.y, 0.001);
  }
}
