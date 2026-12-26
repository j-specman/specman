package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_OVERHANG_TOP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.SELF_LOOP_HEIGHT;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.SELF_LOOP_REACH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceSelfMessageTest {
  private static final String CALL_WITH_SELF_CALL = "lifeline A (11111111)\nlifeline B (22222222)\n"
      + "message (aaaaaaa1) 11111111 -> 22222222 \"call\"\n"
      + "message (aaaaaaa2) 22222222 -> 22222222 \"self\"\n"
      + "message (aaaaaaa4) 22222222 -> 11111111 \"after\"\n"
      + "return (aaaaaaa3) 22222222 -> 11111111\n"
      + "activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa3\n"
      + "activation (bbbbbbb2) 22222222 from aaaaaaa2 to aaaaaaa2\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());

  private SequenceDiagramLayout laidOut(String elements) throws SequenceDiagramParseException {
    return layouter.laidOut(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  /** The arrow leaves the outer bar to the right, runs down and comes back to the nested bar which the call starts. */
  @Test
  void loopToNestedBar() throws Exception {
    SequenceDiagramLayout layout = laidOut(CALL_WITH_SELF_CALL);

    MessageArea loop = layout.messageAreas.get(1);
    ActivationArea outer = layout.activationAreas.get(0);
    ActivationArea nested = layout.activationAreas.get(1);
    assertEquals(outer.bar.getMaxX(), loop.fromX, 0.001);
    assertEquals(nested.bar.getMaxX(), loop.toX, 0.001);
    assertEquals(loop.arrowY + SELF_LOOP_HEIGHT, loop.arrivalY, 0.001);
    assertEquals(nested.bar.getMaxX() + SELF_LOOP_REACH, loop.path().get(1).getX(), 0.001);
    assertEquals(loop.arrivalY - ACTIVATION_OVERHANG_TOP, nested.bar.y, 0.001);
    assertEquals(1, nested.level);
  }

  /** Without the names of its activations the loop leaves the bar which covers it and arrives at the one it starts. */
  @Test
  void barsOfBothEnds() throws Exception {
    SequenceDiagramLayout layout = laidOut(CALL_WITH_SELF_CALL);

    MessageArea loop = layout.messageAreas.get(1);
    assertSame(layout.activationAreas.get(0), layout.activationOf(loop.message, true));
    assertSame(layout.activationAreas.get(1), layout.activationOf(loop.message, false));
    assertTrue(layout.messagesAtBar(layout.activationAreas.get(1)).contains(loop.message));
  }

  /** An asynchronous self message starts no bar, it comes back to the bar it left. */
  @Test
  void asyncComesBackToSameBar() throws Exception {
    SequenceDiagramLayout layout = laidOut("lifeline A (11111111)\nlifeline B (22222222)\n"
        + "message (aaaaaaa1) 11111111 -> 22222222\n"
        + "async (aaaaaaa2) 22222222 -> 22222222 \"again\"\n"
        + "return (aaaaaaa3) 22222222 -> 11111111\n"
        + "activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa3");

    MessageArea loop = layout.messageAreas.get(1);
    double barEdge = layout.activationAreas.get(0).bar.getMaxX();
    assertEquals(barEdge, loop.fromX, 0.001);
    assertEquals(barEdge, loop.toX, 0.001);
  }

  /** The next row starts below the loop, not at its first arrow. */
  @Test
  void nextRowBelowLoop() throws Exception {
    SequenceDiagramLayout layout = laidOut(CALL_WITH_SELF_CALL);

    assertTrue(layout.messageAreas.get(2).arrowY > layout.messageAreas.get(1).arrivalY);
  }

  /** The loop is part of the picture, so the scene is wide enough for it. */
  @Test
  void sceneHoldsLoop() throws Exception {
    SequenceDiagramLayout layout = laidOut(CALL_WITH_SELF_CALL);

    double loopX = layout.messageAreas.get(1).path().get(1).getX();
    assertTrue(layout.scene.x + layout.scene.width >= loopX);
  }

  /** Only a call or an asynchronous message can leave a lifeline and come back to it. */
  @Test
  void returnCreateAndDeleteCantLoop() {
    for (String kind : new String[] {"return", "create", "delete"}) {
      SequenceDiagramParseException error = assertThrows(SequenceDiagramParseException.class,
          () -> laidOut("lifeline A (11111111)\n" + kind + " 11111111 -> 11111111"));
      assertTrue(error.getMessage().contains("same lifeline"), error.getMessage());
    }
  }
}
