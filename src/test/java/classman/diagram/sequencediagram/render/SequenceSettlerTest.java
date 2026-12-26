package classman.diagram.sequencediagram.render;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The settler: every row gets a y, the structure wins over stale hints, a push moves the rows below together. */
class SequenceSettlerTest {
  private static final String LIFELINES = "lifeline A (11111111)\nlifeline B (22222222)\nlifeline C (33333333)\n";
  private static final String ONE = "message 11111111 -> 22222222 \"one\"\n";
  private static final String TWO = "message 22222222 -> 33333333 \"two\"\n";
  private static final String THREE = "message 33333333 -> 11111111 \"three\"\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());
  private final SequenceSettler settler = new SequenceSettler(layouter::laidOut);

  private SequenceDiagramModel_V001 parsed(String elements) throws SequenceDiagramParseException {
    return parser.parse("sequencediagram {\n" + LIFELINES + elements + "\n}");
  }

  private List<Integer> settledYs(String elements) throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parsed(elements);
    settler.settle(model);
    return rowYs(model);
  }

  /** The y of every row in the order of the source. */
  private static List<Integer> rowYs(SequenceDiagramModel_V001 model) {
    List<Integer> ys = new ArrayList<>();
    for (AbstractElementModel_V001 element : model.allElements()) {
      if (element instanceof MessageModel_V001 message) {
        ys.add(message.y);
      } else if (element instanceof DestroyModel_V001 destroy) {
        ys.add(destroy.y);
      } else if (element instanceof FragmentModel_V001 fragment) {
        ys.add(fragment.y);
      }
    }
    return ys;
  }

  /** A diagram without any y gets the y which the flow gives, and the scene stays the same. */
  @Test
  void flowYs() throws Exception {
    String elements = ONE + TWO + THREE;
    SequenceDiagramLayout before = layouter.laidOut(parsed(elements));
    SequenceDiagramModel_V001 model = parsed(elements);

    settler.settle(model);

    SequenceDiagramLayout after = layouter.laidOut(model);
    for (int i = 0; i < 3; i++) {
      assertEquals(before.messageAreas.get(i).arrowY, after.messageAreas.get(i).arrowY, 0.001);
      assertEquals(before.messageAreas.get(i).arrowY, rowYs(model).get(i), 0.001);
    }
  }

  /** A row without y which fits into the gap between two rows with y moves nothing. */
  @Test
  void rowInAGap() throws Exception {
    int first = settledYs(ONE + TWO + THREE).get(0);
    int third = first + 300;

    List<Integer> ys = settledYs("message y=" + first + " 11111111 -> 22222222 \"one\"\n" + TWO
        + "message y=" + third + " 33333333 -> 11111111 \"three\"\n");

    assertEquals(first, ys.get(0));
    assertEquals(third, ys.get(2));
    assertTrue(first < ys.get(1) && ys.get(1) < third);
  }

  /** A row which does not fit pushes the rows below it down together: their distances stay. */
  @Test
  void rowWhichDoesNotFit() throws Exception {
    List<Integer> base = settledYs(ONE + TWO + THREE);
    String tight = "message y=" + base.get(0) + " 11111111 -> 22222222 \"one\"\n";
    String second = "message y=" + base.get(1) + " 22222222 -> 33333333 \"two\"\n";
    String third = "message y=" + base.get(2) + " 33333333 -> 11111111 \"three\"\n";

    List<Integer> ys = settledYs(tight + "message 11111111 -> 33333333 \"inserted\"\n" + second + third);

    int shift = ys.get(2) - base.get(1);
    assertTrue(shift > 0);
    assertEquals(base.get(0), ys.get(0));
    assertTrue(ys.get(0) < ys.get(1) && ys.get(1) < ys.get(2));
    assertEquals(base.get(2) + shift, ys.get(3));
  }

  /** Where the y contradicts the order of the source, the order wins and the row stands after the one before. */
  @Test
  void staleOrder() throws Exception {
    List<Integer> ys = settledYs("message y=300 11111111 -> 22222222 \"one\"\n"
        + "message y=100 22222222 -> 33333333 \"two\"\n");

    assertEquals(300, ys.get(0));
    assertTrue(ys.get(1) >= ys.get(0));
  }

  /** The top of a fragment is a row: it is pushed below the message before it, and the content follows it. */
  @Test
  void fragmentRows() throws Exception {
    List<Integer> ys = settledYs("message y=200 11111111 -> 22222222 \"one\"\n"
        + "fragment y=50 alt { operand { message 22222222 -> 33333333 \"inner\" } }\n");

    assertEquals(200, ys.get(0));
    assertTrue(ys.get(1) > ys.get(0));
    assertTrue(ys.get(2) > ys.get(1));
  }

  /** A destroy is a row too and gets its y. */
  @Test
  void destroyRow() throws Exception {
    List<Integer> ys = settledYs(ONE + "destroy 22222222\n");

    assertTrue(ys.get(1) > ys.get(0));
  }

  /** Settling a settled diagram changes nothing. */
  @Test
  void idempotence() throws Exception {
    SequenceDiagramModel_V001 model = parsed(ONE + "message y=1 22222222 -> 33333333 \"two\"\n"
        + "fragment alt { operand { " + THREE + "} }\n");
    settler.settle(model);
    List<Integer> once = rowYs(model);

    settler.settle(model);

    assertEquals(once, rowYs(model));
  }

  /** A diagram is settled after settling, but not before if rows have no y or stand too high. */
  @Test
  void settledState() throws Exception {
    SequenceDiagramModel_V001 withoutY = parsed(ONE + TWO);
    SequenceDiagramModel_V001 tooHigh = parsed("message y=300 11111111 -> 22222222 \"one\"\n"
        + "message y=100 22222222 -> 33333333 \"two\"\n");

    assertFalse(settler.isSettled(withoutY));
    assertFalse(settler.isSettled(tooHigh));
    settler.settle(withoutY);
    settler.settle(tooHigh);
    assertTrue(settler.isSettled(withoutY));
    assertTrue(settler.isSettled(tooHigh));
  }
}
