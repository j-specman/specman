package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_MIN_HEIGHT;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_NESTING_SHIFT;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_OVERHANG_BOTTOM;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_OVERHANG_TOP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_WIDTH;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.LIFELINE_TAIL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceActivationLayoutTest {
  private static final String TWO_LIFELINES = "lifeline A (11111111)\nlifeline B (22222222)\n";
  private static final String CALL_AND_RETURN = "message (aaaaaaa1) 11111111 -> 22222222\n"
      + "return (aaaaaaa2) 22222222 -> 11111111\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());

  private SequenceDiagramLayout laidOut(String elements) throws SequenceDiagramParseException {
    return layouter.laidOut(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  /** The bar is centered on its lifeline and reaches from a little above the arrow of the call to a little below the
   * arrow of the return. */
  @Test
  void barBetweenCallAndReturn() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES + CALL_AND_RETURN
        + "activation 22222222 from aaaaaaa1 to aaaaaaa2");

    ActivationArea area = layout.activationAreas.get(0);
    assertEquals(layout.lifelineAreas.get(1).centerX(), area.bar.getCenterX(), 0.001);
    assertEquals(ACTIVATION_WIDTH, area.bar.width, 0.001);
    assertEquals(layout.messageAreas.get(0).arrowY - ACTIVATION_OVERHANG_TOP, area.bar.y, 0.001);
    assertEquals(layout.messageAreas.get(1).arrowY + ACTIVATION_OVERHANG_BOTTOM, area.bar.getMaxY(), 0.001);
    assertTrue(layout.scene.elements.stream().anyMatch(element -> element instanceof SceneRectangle rectangle
        && rectangle.x == area.bar.x && rectangle.y == area.bar.y && rectangle.height == area.bar.height));
  }

  /** A bar which starts and ends at the same message, as the editor makes it, has the least height of a bar: a little
   * above the arrow, the rest below. */
  @Test
  void shortBar() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES + CALL_AND_RETURN
        + "activation 22222222 from aaaaaaa1 to aaaaaaa1");

    ActivationArea area = layout.activationAreas.get(0);
    assertEquals(ACTIVATION_MIN_HEIGHT, area.bar.height, 0.001);
    assertEquals(layout.messageAreas.get(0).arrowY - ACTIVATION_OVERHANG_TOP, area.bar.y, 0.001);
  }

  /** The short bars of two rows which follow each other don't touch, so they stay two bars on the line. */
  @Test
  void shortBarsOfNeighboringRowsApart() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES + CALL_AND_RETURN
        + "activation 22222222 from aaaaaaa1 to aaaaaaa1\nactivation 22222222 from aaaaaaa2 to aaaaaaa2");

    ActivationArea first = layout.activationAreas.get(0);
    ActivationArea second = layout.activationAreas.get(1);
    assertTrue(second.bar.y > first.bar.getMaxY());
    assertEquals(0, second.level);
  }

  /** Below its lowest bar a lifeline goes on for the tail, to leave room for the next message. Without a bar it ends the
   * tail below the last arrow, as before. */
  @Test
  void lifelinesReachBelowTheLowestBar() throws Exception {
    SequenceDiagramLayout withBar = laidOut(TWO_LIFELINES + "message (aaaaaaa1) 11111111 -> 22222222\n"
        + "activation 22222222 from aaaaaaa1 to aaaaaaa1");
    SequenceDiagramLayout withoutBar = laidOut(TWO_LIFELINES + "message (aaaaaaa1) 11111111 -> 22222222");

    double barBottom = withBar.activationAreas.get(0).bar.getMaxY();
    assertEquals(barBottom + LIFELINE_TAIL, withBar.lifelineAreas.get(0).lineBottom, 0.001);
    assertEquals(barBottom + LIFELINE_TAIL, withBar.lifelineAreas.get(1).lineBottom, 0.001);
    assertEquals(withoutBar.messageAreas.get(0).arrowY + LIFELINE_TAIL, withoutBar.lifelineAreas.get(1).lineBottom,
        0.001);
  }

  /** The extension makes the bar longer than its end message needs, and the lifelines reach below it. */
  @Test
  void extendedBar() throws Exception {
    SequenceDiagramLayout plain = laidOut(TWO_LIFELINES + CALL_AND_RETURN
        + "activation 22222222 from aaaaaaa1 to aaaaaaa2");
    SequenceDiagramLayout extended = laidOut(TWO_LIFELINES + CALL_AND_RETURN
        + "activation 22222222 from aaaaaaa1 to aaaaaaa2 extend=20");

    ActivationArea bar = extended.activationAreas.get(0);
    assertEquals(plain.activationAreas.get(0).bar.height + 20, bar.bar.height, 0.001);
    assertEquals(bar.bar.getMaxY() + LIFELINE_TAIL, extended.lifelineAreas.get(1).lineBottom, 0.001);
  }

  /** The messages only give the rows of a bar, they needn't touch its lifeline. */
  @Test
  void rowsOfMessagesOfOtherLifelines() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES + "lifeline C (33333333)\n" + CALL_AND_RETURN
        + "activation 33333333 from aaaaaaa1 to aaaaaaa2");

    ActivationArea area = layout.activationAreas.get(0);
    assertEquals(layout.messageAreas.get(0).arrowY - ACTIVATION_OVERHANG_TOP, area.bar.y, 0.001);
    assertEquals(layout.messageAreas.get(1).arrowY + ACTIVATION_OVERHANG_BOTTOM, area.bar.getMaxY(), 0.001);
  }

  /** A bar doesn't reach beyond the X which ends its lifeline. */
  @Test
  void barEndsAtTheX() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES + "message (aaaaaaa1) 11111111 -> 22222222\n"
        + "delete (aaaaaaa2) 11111111 -> 22222222\nactivation 22222222 from aaaaaaa1 to aaaaaaa2");

    assertEquals(layout.messageAreas.get(1).arrowY, layout.activationAreas.get(0).bar.getMaxY(), 0.001);
  }

  /** Without an end message the bar runs to the end of its lifeline, which a destroy brings forward. */
  @Test
  void barToTheEndOfTheLifeline() throws Exception {
    SequenceDiagramLayout open = laidOut(TWO_LIFELINES + CALL_AND_RETURN + "activation 22222222 from aaaaaaa1");
    SequenceDiagramLayout destroyed = laidOut(TWO_LIFELINES + CALL_AND_RETURN
        + "destroy 22222222\nactivation 22222222 from aaaaaaa1");

    assertEquals(open.lifelineAreas.get(1).lineBottom, open.activationAreas.get(0).bar.getMaxY(), 0.001);
    assertEquals(destroyed.lifelineAreas.get(1).lineBottom, destroyed.activationAreas.get(0).bar.getMaxY(), 0.001);
  }

  /** A bar which overlaps another one stands right of it, one which starts after the other has ended stays on the line. */
  @Test
  void overlappingBarsAreShifted() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES
        + "message (aaaaaaa1) 11111111 -> 22222222\nmessage (aaaaaaa2) 11111111 -> 22222222\n"
        + "return (aaaaaaa3) 22222222 -> 11111111\nreturn (aaaaaaa4) 22222222 -> 11111111\n"
        + "message (aaaaaaa5) 11111111 -> 22222222\nreturn (aaaaaaa6) 22222222 -> 11111111\n"
        + "activation 22222222 from aaaaaaa1 to aaaaaaa4\nactivation 22222222 from aaaaaaa2 to aaaaaaa3\n"
        + "activation 22222222 from aaaaaaa5 to aaaaaaa6");

    ActivationArea outer = layout.activationAreas.get(0);
    ActivationArea inner = layout.activationAreas.get(1);
    ActivationArea next = layout.activationAreas.get(2);
    assertEquals(0, outer.level);
    assertEquals(1, inner.level);
    assertEquals(outer.bar.x + ACTIVATION_NESTING_SHIFT, inner.bar.x, 0.001);
    assertEquals(0, next.level);
    assertEquals(outer.bar.x, next.bar.x, 0.001);
  }

  /** The call ends at the border of the bar which faces its start, and the return starts there. */
  @Test
  void arrowsMeetTheBar() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES + CALL_AND_RETURN
        + "activation 22222222 from aaaaaaa1 to aaaaaaa2");

    ActivationArea area = layout.activationAreas.get(0);
    assertEquals(layout.lifelineAreas.get(0).centerX(), layout.messageAreas.get(0).fromX, 0.001);
    assertEquals(area.bar.x, layout.messageAreas.get(0).toX, 0.001);
    assertEquals(area.bar.x, ((SceneLine) layout.messageAreas.get(0).line).x2, 0.001);
    assertEquals(area.bar.x, layout.messageAreas.get(1).fromX, 0.001);
  }

  /** An arrow meets the bar which its message starts or ends, also the shifted one of a nested pair, which it reaches
   * across the bar below. */
  @Test
  void arrowsMeetTheirOwnNestedBar() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES
        + "message (aaaaaaa1) 11111111 -> 22222222\nmessage (aaaaaaa2) 11111111 -> 22222222\n"
        + "return (aaaaaaa3) 22222222 -> 11111111\nreturn (aaaaaaa4) 22222222 -> 11111111\n"
        + "activation 22222222 from aaaaaaa1 to aaaaaaa4\nactivation 22222222 from aaaaaaa2 to aaaaaaa3");

    ActivationArea outer = layout.activationAreas.get(0);
    ActivationArea inner = layout.activationAreas.get(1);
    assertEquals(outer.bar.x, layout.messageAreas.get(0).toX, 0.001);
    assertEquals(inner.bar.x, layout.messageAreas.get(1).toX, 0.001);
    assertEquals(inner.bar.x, layout.messageAreas.get(2).fromX, 0.001);
    assertEquals(outer.bar.x, layout.messageAreas.get(3).fromX, 0.001);
  }

  /** A message which neither starts nor ends a bar meets the innermost bar which is there. */
  @Test
  void arrowInsideNestedBars() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES
        + "message (aaaaaaa1) 11111111 -> 22222222\nmessage (aaaaaaa2) 11111111 -> 22222222\n"
        + "message 11111111 -> 22222222\n"
        + "return (aaaaaaa3) 22222222 -> 11111111\nreturn (aaaaaaa4) 22222222 -> 11111111\n"
        + "activation 22222222 from aaaaaaa1 to aaaaaaa4\nactivation 22222222 from aaaaaaa2 to aaaaaaa3");

    assertEquals(layout.activationAreas.get(1).bar.x, layout.messageAreas.get(2).toX, 0.001);
  }

  /** From the right, an arrow meets the right border of its bar. */
  @Test
  void arrowsFromTheRightMeetTheShiftedBar() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES + "lifeline C (33333333)\n"
        + "message (aaaaaaa1) 11111111 -> 22222222\nmessage (aaaaaaa2) 33333333 -> 22222222\n"
        + "return (aaaaaaa3) 22222222 -> 33333333\nreturn (aaaaaaa4) 22222222 -> 11111111\n"
        + "activation 22222222 from aaaaaaa1 to aaaaaaa4\nactivation 22222222 from aaaaaaa2 to aaaaaaa3");

    ActivationArea outer = layout.activationAreas.get(0);
    ActivationArea inner = layout.activationAreas.get(1);
    assertEquals(outer.bar.x, layout.messageAreas.get(0).toX, 0.001);
    assertEquals(inner.bar.getMaxX(), layout.messageAreas.get(1).toX, 0.001);
    assertEquals(inner.bar.getMaxX(), layout.messageAreas.get(2).fromX, 0.001);
  }

  /** An end which names its bar meets that one, also where a bar of a higher level lies on the row: the arrow hangs at
   * the outer bar of a nested pair and reaches it across the inner one. */
  @Test
  void namedActivationOverridesTheInnermost() throws Exception {
    String nested = TWO_LIFELINES
        + "message (aaaaaaa1) 11111111 -> 22222222\nmessage (aaaaaaa2) 11111111 -> 22222222\n"
        + "message 11111111 -> 22222222 %s\n"
        + "return (aaaaaaa3) 22222222 -> 11111111\nreturn (aaaaaaa4) 22222222 -> 11111111\n"
        + "activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa4\n"
        + "activation (eeeeee02) 22222222 from aaaaaaa2 to aaaaaaa3";

    SequenceDiagramLayout derived = laidOut(nested.formatted(""));
    SequenceDiagramLayout named = laidOut(nested.formatted("arrives(eeeeee01)"));

    assertEquals(derived.activationAreas.get(1).bar.x, derived.messageAreas.get(2).toX, 0.001);
    assertEquals(named.activationAreas.get(0).bar.x, named.messageAreas.get(2).toX, 0.001);
  }

  /** The start of an arrow can name its bar too. */
  @Test
  void namedActivationAtTheStart() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES
        + "message (aaaaaaa1) 11111111 -> 22222222\nmessage (aaaaaaa2) 11111111 -> 22222222\n"
        + "message 22222222 -> 11111111 leaves(eeeeee01)\n"
        + "return (aaaaaaa3) 22222222 -> 11111111\nreturn (aaaaaaa4) 22222222 -> 11111111\n"
        + "activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa4\n"
        + "activation (eeeeee02) 22222222 from aaaaaaa2 to aaaaaaa3");

    assertEquals(layout.activationAreas.get(0).bar.x, layout.messageAreas.get(2).fromX, 0.001);
  }

  /** A named bar must exist and stand on the lifeline of that end, and a lost or found end and the end of a create or a
   * delete have no bar to name. */
  @Test
  void namedActivationWhichDoesntFit() {
    String bars = TWO_LIFELINES + CALL_AND_RETURN + "activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa2\n";

    assertThrows(IllegalArgumentException.class, () -> laidOut(bars + "message 22222222 -> 11111111 arrives(eeeeee09)"));
    assertThrows(IllegalArgumentException.class, () -> laidOut(bars + "message 11111111 -> 22222222 leaves(eeeeee01)"));
    assertThrows(IllegalArgumentException.class, () -> laidOut(bars + "message 22222222 -> lost arrives(eeeeee01)"));
    assertThrows(IllegalArgumentException.class, () -> laidOut(TWO_LIFELINES + "lifeline C (33333333)\n"
        + "message (aaaaaaa1) 11111111 -> 22222222\nactivation (eeeeee01) 33333333 from aaaaaaa1\n"
        + "create 11111111 -> 33333333 arrives(eeeeee01)"));
  }

  /** The references of an activation must lead to a lifeline and to messages, and the end can't come before the start. */
  @Test
  void referencesWhichDontFit() {
    String messages = TWO_LIFELINES + CALL_AND_RETURN;

    assertThrows(IllegalArgumentException.class, () -> laidOut(messages + "activation 44444444 from aaaaaaa1"));
    assertThrows(IllegalArgumentException.class, () -> laidOut(messages + "activation 22222222 from bbbbbbb1"));
    assertThrows(IllegalArgumentException.class,
        () -> laidOut(messages + "activation 22222222 from aaaaaaa1 to bbbbbbb1"));
    assertThrows(IllegalArgumentException.class,
        () -> laidOut(messages + "activation 22222222 from aaaaaaa2 to aaaaaaa1"));
  }
}
