package classman.diagram.sequencediagram.editor.push;

import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayouter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hanging a bar onto another lifeline: what goes along, what stays, where it doesn't fit. */
class BarHangingTest {
  private static final String LIFELINES = "lifeline A (11111111) at(100)\nlifeline B (22222222) at(400)\n"
    + "lifeline C (33333333) at(700)\nlifeline D (44444444) at(1000)\n";
  private static final String A = "11111111";
  private static final String B = "22222222";
  private static final String C = "33333333";
  private static final String D = "44444444";
  /** A calls B, B returns. */
  private static final String CALL = "message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\"\n"
    + "return (aaaaaaa2) y=300 22222222 -> 11111111\n"
    + "activation (bbbbbbb2) 22222222 from aaaaaaa1 to aaaaaaa2\n";
  /** B calls itself while it works for A: the nested bar belongs to the self message. */
  private static final String SELF_CALL = "message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\"\n"
    + "message (aaaaaaa3) y=180 22222222 -> 22222222 \"again\"\n"
    + "return (aaaaaaa4) y=320 22222222 -> 11111111\n"
    + "activation (bbbbbbb2) 22222222 from aaaaaaa1 to aaaaaaa4\n"
    + "activation (bbbbbbb3) 22222222 from aaaaaaa3 to aaaaaaa3\n";
  /** B works for A, and in between D calls B, which B answers. */
  private static final String INNER_CALL = "message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\"\n"
    + "message (aaaaaaa3) y=200 44444444 -> 22222222 \"inner\"\n"
    + "return (aaaaaaa5) y=300 22222222 -> 44444444\n"
    + "return (aaaaaaa4) y=400 22222222 -> 11111111\n"
    + "activation (bbbbbbb2) 22222222 from aaaaaaa1 to aaaaaaa4\n"
    + "activation (bbbbbbb3) 22222222 from aaaaaaa3 to aaaaaaa5\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramSerializer_V001 serializer = new SequenceDiagramSerializer_V001();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());
  private final PushSolver solver = new PushSolver(layouter::laidOut);

  private SequenceDiagramModel_V001 modelOf(String elements) throws SequenceDiagramParseException {
    return parser.parse("sequencediagram {\n" + LIFELINES + elements + "\n}");
  }

  private static MessageModel_V001 message(SequenceDiagramModel_V001 model, String id) {
    return model.messages().stream().filter(message -> id.equals(message.id)).findFirst().orElseThrow();
  }

  private static ActivationModel_V001 bar(SequenceDiagramModel_V001 model, String id) {
    return model.activations().stream().filter(activation -> id.equals(activation.id)).findFirst().orElseThrow();
  }

  /** The call and its return go to the other lifeline, at the same height. */
  @Test
  void callAndReturnFollowTheBar() throws Exception {
    SequenceDiagramModel_V001 model = modelOf(CALL);
    double callY = layouter.laidOut(model).areaOf(message(model, "aaaaaaa1")).arrowY;

    solver.hangBar(model, bar(model, "bbbbbbb2"), C);

    assertEquals(C, bar(model, "bbbbbbb2").lifelineId);
    assertEquals(C, message(model, "aaaaaaa1").toId);
    assertEquals(C, message(model, "aaaaaaa2").fromId);
    assertEquals(A, message(model, "aaaaaaa1").fromId);
    assertEquals(callY, layouter.laidOut(model).areaOf(message(model, "aaaaaaa1")).arrowY, 0.01);
  }

  /** The nested bar of a self message goes with its outer bar, and so does the self message. */
  @Test
  void selfCallGoesAlong() throws Exception {
    SequenceDiagramModel_V001 model = modelOf(SELF_CALL);

    solver.hangBar(model, bar(model, "bbbbbbb2"), C);

    assertEquals(C, bar(model, "bbbbbbb3").lifelineId);
    assertEquals(C, message(model, "aaaaaaa3").fromId);
    assertEquals(C, message(model, "aaaaaaa3").toId);
  }

  /** A bar which a self message started belongs to the bar of that message. */
  @Test
  void barOfSelfMessageStays() throws Exception {
    SequenceDiagramModel_V001 model = modelOf(SELF_CALL);

    assertTrue(solver.isBarBound(model, bar(model, "bbbbbbb3")));
    assertFalse(solver.isBarBound(model, bar(model, "bbbbbbb2")));
    assertFalse(solver.canHangBar(model, bar(model, "bbbbbbb3"), C));
    assertThrows(IllegalArgumentException.class, () -> solver.hangBar(model, bar(model, "bbbbbbb3"), C));
  }

  /** A bar which a call from another lifeline started leaves the outer bar alone. */
  @Test
  void innerBarOfACallLeavesAlone() throws Exception {
    SequenceDiagramModel_V001 model = modelOf(INNER_CALL);

    solver.hangBar(model, bar(model, "bbbbbbb3"), C);

    assertEquals(C, bar(model, "bbbbbbb3").lifelineId);
    assertEquals(C, message(model, "aaaaaaa3").toId);
    assertEquals(C, message(model, "aaaaaaa5").fromId);
    assertEquals(B, bar(model, "bbbbbbb2").lifelineId);
    assertEquals(B, message(model, "aaaaaaa1").toId);
    assertEquals(B, message(model, "aaaaaaa4").fromId);
  }

  /** The outer bar takes the inner bar of a call along. */
  @Test
  void outerBarTakesInnerBarAlong() throws Exception {
    SequenceDiagramModel_V001 model = modelOf(INNER_CALL);

    solver.hangBar(model, bar(model, "bbbbbbb2"), C);

    assertEquals(C, bar(model, "bbbbbbb3").lifelineId);
    assertEquals(C, message(model, "aaaaaaa3").toId);
    assertEquals(C, message(model, "aaaaaaa5").fromId);
    assertEquals(C, message(model, "aaaaaaa4").fromId);
  }

  /** Reverting gives the diagram back exactly. */
  @Test
  void revertGivesTheDiagramBack() throws Exception {
    SequenceDiagramModel_V001 model = modelOf(INNER_CALL);
    String before = serializer.serialize(model);

    solver.hangBar(model, bar(model, "bbbbbbb2"), C).revert();

    assertEquals(before, serializer.serialize(model));
  }

  /** A bar of the target lifeline in the span, or too near to it, leaves no room. */
  @Test
  void barOnTheTargetLeavesNoRoom() throws Exception {
    SequenceDiagramModel_V001 inside = modelOf(CALL + "message (aaaaaaa7) y=200 44444444 -> 33333333 \"x\"\n"
      + "return (aaaaaaa8) y=250 33333333 -> 44444444\n"
      + "activation (bbbbbbb7) 33333333 from aaaaaaa7 to aaaaaaa8\n");
    SequenceDiagramModel_V001 near = modelOf(CALL + "message (aaaaaaa7) y=312 44444444 -> 33333333 \"x\"\n"
      + "return (aaaaaaa8) y=360 33333333 -> 44444444\n"
      + "activation (bbbbbbb7) 33333333 from aaaaaaa7 to aaaaaaa8\n");
    SequenceDiagramModel_V001 below = modelOf(CALL + "message (aaaaaaa7) y=500 44444444 -> 33333333 \"x\"\n"
      + "return (aaaaaaa8) y=550 33333333 -> 44444444\n"
      + "activation (bbbbbbb7) 33333333 from aaaaaaa7 to aaaaaaa8\n");

    assertFalse(solver.canHangBar(inside, bar(inside, "bbbbbbb2"), C));
    assertFalse(solver.canHangBar(near, bar(near, "bbbbbbb2"), C));
    assertTrue(solver.canHangBar(below, bar(below, "bbbbbbb2"), C));
  }

  /** The lifeline of the caller is no target: the call would go from it to itself. */
  @Test
  void callerIsNoTarget() throws Exception {
    SequenceDiagramModel_V001 model = modelOf(CALL);

    assertFalse(solver.canHangBar(model, bar(model, "bbbbbbb2"), A));
  }

  /** The lifeline of the bar itself is no target. */
  @Test
  void ownLifelineIsNoTarget() throws Exception {
    SequenceDiagramModel_V001 model = modelOf(CALL);

    assertFalse(solver.canHangBar(model, bar(model, "bbbbbbb2"), B));
  }

  /** A lifeline which is created inside of the span doesn't exist yet where the bar starts. */
  @Test
  void lifelineCreatedLaterIsNoTarget() throws Exception {
    SequenceDiagramModel_V001 model = modelOf(CALL + "create (aaaaaaa7) y=250 44444444 -> 33333333\n");

    assertFalse(solver.canHangBar(model, bar(model, "bbbbbbb2"), C));
  }

  /** A lifeline which ends inside of the span doesn't exist where the bar ends. */
  @Test
  void lifelineDestroyedInTheSpanIsNoTarget() throws Exception {
    SequenceDiagramModel_V001 model = modelOf(CALL + "delete (aaaaaaa7) y=200 44444444 -> 33333333\n");

    assertFalse(solver.canHangBar(model, bar(model, "bbbbbbb2"), C));
  }

  /** A found message which the user put away from the lifeline keeps its distance from it. */
  @Test
  void foundDotKeepsItsDistance() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("async (aaaaaaa1) y=100 found at(250) -> 22222222 \"in\"\n"
      + "activation (bbbbbbb2) 22222222 from aaaaaaa1 to aaaaaaa1\n");
    MessageModel_V001 found = message(model, "aaaaaaa1");
    assertEquals(250, found.openEndX);

    solver.hangBar(model, bar(model, "bbbbbbb2"), C);

    assertEquals(550, found.openEndX);
    assertNull(found.fromId);
  }

  /** The caller of an inner bar is no target for the outer bar either: the inner call would become a self message. */
  @Test
  void callerOfAnInnerBarIsNoTarget() throws Exception {
    SequenceDiagramModel_V001 model = modelOf(INNER_CALL);

    assertFalse(solver.canHangBar(model, bar(model, "bbbbbbb2"), D));
    assertTrue(solver.canHangBar(model, bar(model, "bbbbbbb2"), C));
  }
}
