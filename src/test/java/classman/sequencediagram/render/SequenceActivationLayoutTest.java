package classman.sequencediagram.render;

import classman.common.render.FixedTextMeasurer;
import classman.common.render.SceneRectangle;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import static classman.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_NESTING_SHIFT;
import static classman.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_WIDTH;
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

  /** The bar is centered on its lifeline and reaches from the arrow of the call to the arrow of the return. */
  @Test
  void barBetweenCallAndReturn() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES + CALL_AND_RETURN
        + "activation 22222222 from aaaaaaa1 to aaaaaaa2");

    ActivationArea area = layout.activationAreas.get(0);
    assertEquals(layout.lifelineAreas.get(1).centerX(), area.bar.getCenterX(), 0.001);
    assertEquals(ACTIVATION_WIDTH, area.bar.width, 0.001);
    assertEquals(layout.messageAreas.get(0).arrowY, area.bar.y, 0.001);
    assertEquals(layout.messageAreas.get(1).arrowY, area.bar.getMaxY(), 0.001);
    assertTrue(layout.scene.elements.stream().anyMatch(element -> element instanceof SceneRectangle rectangle
        && rectangle.x == area.bar.x && rectangle.y == area.bar.y && rectangle.height == area.bar.height));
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

  /** A bar which overlaps another one stands right of it, one which starts where the other ends stays on the line. */
  @Test
  void overlappingBarsAreShifted() throws Exception {
    SequenceDiagramLayout layout = laidOut(TWO_LIFELINES
        + "message (aaaaaaa1) 11111111 -> 22222222\nmessage (aaaaaaa2) 11111111 -> 22222222\n"
        + "return (aaaaaaa3) 22222222 -> 11111111\nreturn (aaaaaaa4) 22222222 -> 11111111\n"
        + "message (aaaaaaa5) 11111111 -> 22222222\n"
        + "activation 22222222 from aaaaaaa1 to aaaaaaa4\nactivation 22222222 from aaaaaaa2 to aaaaaaa3\n"
        + "activation 22222222 from aaaaaaa4 to aaaaaaa5");

    ActivationArea outer = layout.activationAreas.get(0);
    ActivationArea inner = layout.activationAreas.get(1);
    ActivationArea next = layout.activationAreas.get(2);
    assertEquals(0, outer.level);
    assertEquals(1, inner.level);
    assertEquals(outer.bar.x + ACTIVATION_NESTING_SHIFT, inner.bar.x, 0.001);
    assertEquals(0, next.level);
    assertEquals(outer.bar.x, next.bar.x, 0.001);
  }

  /** The references of an activation must lead to the lifeline and to messages which touch it, in the right order. */
  @Test
  void referencesWhichDontFit() {
    String threeMessages = TWO_LIFELINES + CALL_AND_RETURN + "lifeline C (33333333)\n"
        + "message (aaaaaaa3) 11111111 -> 33333333\n";

    assertThrows(IllegalArgumentException.class, () -> laidOut(threeMessages + "activation 44444444 from aaaaaaa1"));
    assertThrows(IllegalArgumentException.class, () -> laidOut(threeMessages + "activation 22222222 from bbbbbbb1"));
    assertThrows(IllegalArgumentException.class, () -> laidOut(threeMessages + "activation 22222222 from aaaaaaa3"));
    assertThrows(IllegalArgumentException.class,
        () -> laidOut(threeMessages + "activation 22222222 from aaaaaaa2 to aaaaaaa1"));
    assertThrows(IllegalArgumentException.class,
        () -> laidOut(threeMessages + "activation 22222222 from aaaaaaa1 to aaaaaaa1"));
  }
}
