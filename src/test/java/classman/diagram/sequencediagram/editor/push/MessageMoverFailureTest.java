package classman.diagram.sequencediagram.editor.push;

import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import classman.diagram.sequencediagram.render.SequenceDiagramLayouter;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A move which fails half way leaves the model as it was: the drag has nothing to take back then, so what is written
 * and not given back stays for good. */
class MessageMoverFailureTest {
  private static final String SOURCE = "sequencediagram {\n"
    + "lifeline A (11111111)\nlifeline B (22222222)\nlifeline C (33333333)\n"
    + "message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "message (aaaaaaa2) y=150 22222222 -> 33333333 \"work\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "return (aaaaaaa3) y=250 33333333 -> 22222222 leaves(bbbbbbb2) arrives(bbbbbbb1)\n"
    + "message (aaaaaaa4) y=300 22222222 -> 22222222 \"again\" leaves(bbbbbbb1) arrives(bbbbbbb3)\n"
    + "return (aaaaaaa5) y=400 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa5\n"
    + "activation (bbbbbbb2) 33333333 from aaaaaaa2 to aaaaaaa3\n"
    + "activation (bbbbbbb3) 22222222 from aaaaaaa4 to aaaaaaa4\n}";

  /** However late the layout fails during a move of a message with its bar, nothing stays written. */
  @Test
  void failingLayoutLeavesTheModelAsItWas() throws Exception {
    SequenceDiagramSerializer_V001 serializer = new SequenceDiagramSerializer_V001();
    int failures = 0;
    for (int failAt = 1; failAt < 60; failAt++) {
      SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(SOURCE);
      String before = serializer.serialize(model);
      AtomicInteger calls = new AtomicInteger();
      SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());
      int failingCall = failAt;
      MessageMover mover = new MessageMover(layoutOf -> {
        if (calls.incrementAndGet() == failingCall) {
          throw new IllegalStateException("fails at call " + failingCall);
        }
        return layouter.laidOut(layoutOf);
      });
      MessageModel_V001 call = model.messages().get(1);

      try {
        mover.down(model, call, 80, List.of());
      }
      catch (IllegalStateException expected) {
        failures++;
      }

      if (calls.get() >= failAt) {
        assertEquals(before, serializer.serialize(model), "layout fails at call " + failAt);
      }
    }
    assertEquals(true, failures >= 5, "the move should ask the layout often enough: " + failures);
  }
}
