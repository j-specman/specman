package classman.sequencediagram.render;

import classman.common.render.FixedTextMeasurer;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the layout does with the events inside of fragments, until the boxes of the fragments are drawn. */
class SequenceFragmentLayoutTest {
  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());

  /** A message inside of an operand is laid out in the time of the source, like one outside of a fragment. */
  @Test
  void eventsInsideOfFragmentsTakeTheirRows() throws Exception {
    SequenceDiagramLayout layout = layouter.laidOut(parser.parse("sequencediagram {\n"
        + "lifeline A (11111111)\nlifeline B (22222222)\n"
        + "message 11111111 -> 22222222 \"one\"\n"
        + "fragment alt { operand \"g\" { message 22222222 -> 11111111 \"two\" }\n"
        + "  operand { message 11111111 -> 22222222 \"three\" fragment opt { operand { destroy 22222222 } } } }\n"
        + "}"));

    assertEquals(3, layout.messageAreas.size());
    assertTrue(layout.messageAreas.get(0).arrowY < layout.messageAreas.get(1).arrowY);
    assertTrue(layout.messageAreas.get(1).arrowY < layout.messageAreas.get(2).arrowY);
    assertEquals(1, layout.destroyAreas.size());
    assertTrue(layout.messageAreas.get(2).arrowY < layout.destroyAreas.get(0).y);
  }
}
