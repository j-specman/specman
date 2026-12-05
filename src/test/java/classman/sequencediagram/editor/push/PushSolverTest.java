package classman.sequencediagram.editor.push;

import classman.common.render.FixedTextMeasurer;
import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.SequenceDiagramLayout;
import classman.sequencediagram.render.SequenceDiagramLayouter;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What pushing a bar or a message down does to the rest of the diagram: rules 5 to 8 and 10 of the editor specification. */
class PushSolverTest {
  private static final String LIFELINES = "lifeline A (11111111)\nlifeline B (22222222)\nlifeline C (33333333)\n"
    + "lifeline D (44444444)\n";
  private static final double ONE_UNIT = 1;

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

  private static ActivationModel_V001 activation(SequenceDiagramModel_V001 model, String id) {
    return model.activations().stream().filter(activation -> id.equals(activation.id)).findFirst().orElseThrow();
  }

  private double arrowY(SequenceDiagramModel_V001 model, String messageId) {
    return layouter.laidOut(model).areaOf(message(model, messageId)).arrowY;
  }

  private List<String> messageIds(SequenceDiagramModel_V001 model) {
    return model.messages().stream().map(message -> message.id).toList();
  }

  /** The call moves down and takes the bars it starts along; the return which hangs at them moves by as much, although
   * it was far enough below not to be pushed (rule 10). */
  @Test
  void callCarriesItsBars() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\"\n"
      + "return (aaaaaaa2) y=300 22222222 -> 11111111\n"
      + "activation (bbbbbbb1) 11111111 from aaaaaaa1 to aaaaaaa2\n"
      + "activation (bbbbbbb2) 22222222 from aaaaaaa1 to aaaaaaa2");
    double barTop = layouter.laidOut(model).areaOf(activation(model, "bbbbbbb2")).bar.y;

    solver.pushMessageDown(model, message(model, "aaaaaaa1"), 50);

    assertEquals(150, arrowY(model, "aaaaaaa1"), ONE_UNIT);
    assertEquals(350, arrowY(model, "aaaaaaa2"), ONE_UNIT);
    assertEquals(barTop + 50, layouter.laidOut(model).areaOf(activation(model, "bbbbbbb2")).bar.y, ONE_UNIT);
  }

  /** Pushing a bar down is pushing the messages at it down: its call and its return. */
  @Test
  void barCarriesItsMessages() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\"\n"
      + "return (aaaaaaa2) y=300 22222222 -> 11111111\n"
      + "activation (bbbbbbb1) 11111111 from aaaaaaa1 to aaaaaaa2\n"
      + "activation (bbbbbbb2) 22222222 from aaaaaaa1 to aaaaaaa2");

    solver.pushBarDown(model, activation(model, "bbbbbbb2"), 50);

    assertEquals(150, arrowY(model, "aaaaaaa1"), ONE_UNIT);
    assertEquals(350, arrowY(model, "aaaaaaa2"), ONE_UNIT);
  }

  /** A message which is moved below the bottom of a bar it hangs at, but doesn't start, makes that bar longer (rule 5). */
  @Test
  void barOfTheOtherEndReachesDown() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"outer\"\n"
      + "message (aaaaaaa2) y=140 11111111 -> 22222222 \"inner\" leaves(bbbbbbb1) arrives(bbbbbbb3)\n"
      + "activation (bbbbbbb1) 11111111 from aaaaaaa1 to aaaaaaa1 extend=200\n"
      + "activation (bbbbbbb2) 22222222 from aaaaaaa1 to aaaaaaa1\n"
      + "activation (bbbbbbb3) 22222222 from aaaaaaa2 to aaaaaaa2");

    solver.pushMessageDown(model, message(model, "aaaaaaa2"), 400);

    SequenceDiagramLayout layout = layouter.laidOut(model);
    ActivationArea outer = layout.areaOf(activation(model, "bbbbbbb1"));
    assertTrue(activation(model, "bbbbbbb1").extension > 200);
    assertTrue(outer.bar.getMaxY() >= 540);
    assertEquals(100, arrowY(model, "aaaaaaa1"), ONE_UNIT);
  }

  /** A message which has nothing to do with the moved one, no lifeline in common, stays where it is, and the moved one
   * comes behind it in the source (decision 1 of B2). */
  @Test
  void unrelatedMessageStays() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "message (aaaaaaa2) y=150 33333333 -> 44444444 \"other\"");

    solver.pushMessageDown(model, message(model, "aaaaaaa1"), 200);

    assertEquals(List.of("aaaaaaa2", "aaaaaaa1"), messageIds(model));
    assertEquals(150, arrowY(model, "aaaaaaa2"), ONE_UNIT);
    assertEquals(300, arrowY(model, "aaaaaaa1"), ONE_UNIT);
  }

  /** An unrelated message which has no y of its own and followed the moved one gets one, so that it stays where it was
   * and doesn't jump up with the row it used to follow. */
  @Test
  void unrelatedMessageWithoutYIsHeld() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "message (aaaaaaa2) 33333333 -> 44444444 \"other\"");
    double before = arrowY(model, "aaaaaaa2");

    solver.pushMessageDown(model, message(model, "aaaaaaa1"), 200);

    assertEquals(before, arrowY(model, "aaaaaaa2"), ONE_UNIT);
    assertEquals(300, arrowY(model, "aaaaaaa1"), ONE_UNIT);
  }

  /** A message after the moved one is pushed down, but only as far as the time needs: it stands at the height of the moved one,
   * not above it, and keeps its place in the order (rule 5). The y which says where it stands is written. */
  @Test
  void relatedMessageIsPushed() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "message (aaaaaaa2) 22222222 -> 33333333 \"next\"");

    solver.pushMessageDown(model, message(model, "aaaaaaa1"), 200);

    assertEquals(List.of("aaaaaaa1", "aaaaaaa2"), messageIds(model));
    assertTrue(arrowY(model, "aaaaaaa2") >= 300 - ONE_UNIT);
    assertEquals(arrowY(model, "aaaaaaa2"), message(model, "aaaaaaa2").y, ONE_UNIT);
  }

  /** A message pulled down towards a fragment which it does not reach under stands beside it: the fragment stays where it
   * was, nothing is forbidden, and the message goes on at its height. */
  @Test
  void messageBesideFragmentDoesNotPushIt() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=50 33333333 -> 44444444 \"outside\"\n"
      + "fragment (fffffff1) alt covers 11111111 22222222 {\n"
      + "operand \"x\" {\nmessage (aaaaaaa2) y=200 11111111 -> 22222222 \"one\"\n}\n}");
    double top = layouter.laidOut(model).fragmentAreas.get(0).box.y;
    double before = arrowY(model, "aaaaaaa1");

    SequenceModelEdits edits = solver.pushMessageDown(model, message(model, "aaaaaaa1"), 100);

    assertFalse(edits.isForbidden());
    assertEquals(top, layouter.laidOut(model).fragmentAreas.get(0).box.y, ONE_UNIT);
    assertEquals(before + 100, arrowY(model, "aaaaaaa1"), ONE_UNIT);
  }

  /** A message of lifelines which a fragment doesn't cover, which does not reach under its box either, is not taken into
   * it when it goes to the height of it: it stands beside it in the top level, and nothing is forbidden. */
  @Test
  void messageBesideFragmentIsNotTakenIn() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("fragment (fffffff1) alt covers 11111111 22222222 {\n"
      + "operand \"x\" {\nmessage (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n}\n}\n"
      + "message (aaaaaaa2) y=300 33333333 -> 44444444 \"outside\"");

    SequenceModelEdits edits = solver.pushMessageUp(model, message(model, "aaaaaaa2"), 190);

    assertFalse(edits.isForbidden());
    assertTrue(model.elements.contains(message(model, "aaaaaaa2")));
    assertEquals(1, model.fragments().get(0).operands.get(0).events.size());
    assertEquals(110, arrowY(model, "aaaaaaa2"), ONE_UNIT);
  }


  /** The events of an operand reorder among themselves as long as the y stays in the operand. */
  @Test
  void unrelatedMessageStaysInsideOfOperand() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("fragment (fffffff1) alt covers 11111111 44444444 {\n"
      + "operand \"x\" {\n"
      + "message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "message (aaaaaaa2) y=150 33333333 -> 44444444 \"other\"\n"
      + "message (aaaaaaa3) y=300 33333333 -> 44444444 \"last\"\n"
      + "}\n}");

    solver.pushMessageDown(model, message(model, "aaaaaaa1"), 100);

    assertEquals(List.of("aaaaaaa2", "aaaaaaa1", "aaaaaaa3"), messageIds(model));
    assertEquals(1, model.fragments().get(0).operands.size());
    assertEquals(3, model.fragments().get(0).operands.get(0).events.size());
  }

  /** The bar which is moved takes its call along, and by that the nested bar of the call. The outer bar of the target,
   * which the call has nothing to do with, stays (rule 5). */
  @Test
  void nestedTargetMovesOuterTargetStays() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"start\""
      + " leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
      + "message (aaaaaaa2) y=200 11111111 -> 22222222 \"call\" leaves(bbbbbbb3) arrives(bbbbbbb4)\n"
      + "return (aaaaaaa3) y=500 22222222 -> 11111111 leaves(bbbbbbb2) arrives(bbbbbbb1)\n"
      + "activation (bbbbbbb1) 11111111 from aaaaaaa1 to aaaaaaa3\n"
      + "activation (bbbbbbb2) 22222222 from aaaaaaa1 to aaaaaaa3\n"
      + "activation (bbbbbbb3) 11111111 from aaaaaaa2 to aaaaaaa2\n"
      + "activation (bbbbbbb4) 22222222 from aaaaaaa2 to aaaaaaa2");
    SequenceDiagramLayout before = layouter.laidOut(model);
    double outerTargetTop = before.areaOf(activation(model, "bbbbbbb2")).bar.y;
    double outerTargetBottom = before.areaOf(activation(model, "bbbbbbb2")).bar.getMaxY();
    double nestedTop = before.areaOf(activation(model, "bbbbbbb4")).bar.y;

    solver.pushBarDown(model, activation(model, "bbbbbbb3"), 150);

    SequenceDiagramLayout after = layouter.laidOut(model);
    assertEquals(nestedTop + 150, after.areaOf(activation(model, "bbbbbbb4")).bar.y, ONE_UNIT);
    assertEquals(outerTargetTop, after.areaOf(activation(model, "bbbbbbb2")).bar.y, ONE_UNIT);
    assertEquals(outerTargetBottom, after.areaOf(activation(model, "bbbbbbb2")).bar.getMaxY(), ONE_UNIT);
    assertEquals(100, arrowY(model, "aaaaaaa1"), ONE_UNIT);
    assertEquals(500, arrowY(model, "aaaaaaa3"), ONE_UNIT);
    assertEquals(0, activation(model, "bbbbbbb2").extension);
  }

  /** A bar which a self message starts moves down within the bar the message leaves, which stays around it (rule 9). */
  @Test
  void innerBarStaysInsideOfOuterBar() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) 11111111 -> 22222222 \"call\"\n"
      + "message (aaaaaaa2) 22222222 -> 22222222 \"self\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
      + "message (aaaaaaa4) 22222222 -> 11111111 \"after\"\n"
      + "return (aaaaaaa3) 22222222 -> 11111111\n"
      + "activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa3\n"
      + "activation (bbbbbbb2) 22222222 from aaaaaaa2 to aaaaaaa2");
    double selfBefore = arrowY(model, "aaaaaaa2");

    solver.pushBarDown(model, activation(model, "bbbbbbb2"), 100);

    SequenceDiagramLayout layout = layouter.laidOut(model);
    assertEquals(selfBefore + 100, arrowY(model, "aaaaaaa2"), ONE_UNIT);
    assertTrue(layout.areaOf(activation(model, "bbbbbbb1")).bar.getMaxY()
      > layout.areaOf(activation(model, "bbbbbbb2")).bar.getMaxY());
    assertEquals(List.of("aaaaaaa1", "aaaaaaa2", "aaaaaaa4", "aaaaaaa3"), messageIds(model));
  }

  /** A gesture takes back what the push wrote: y, extension and order. */
  @Test
  void revertPutsEverythingBack() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "message (aaaaaaa2) 33333333 -> 44444444 \"other\"\n"
      + "activation (bbbbbbb1) 11111111 from aaaaaaa1 to aaaaaaa1");
    String before = serializer.serialize(model);

    SequenceModelEdits edits = solver.pushMessageDown(model, message(model, "aaaaaaa1"), 100);
    assertTrue(!serializer.serialize(model).equals(before));
    edits.revert();

    assertEquals(before, serializer.serialize(model));
  }

  /** No distance, nothing to push. */
  @Test
  void noDistanceWritesNothing() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"");
    String before = serializer.serialize(model);

    SequenceModelEdits edits = solver.pushMessageDown(model, message(model, "aaaaaaa1"), 0);

    assertTrue(edits.isEmpty());
    assertEquals(before, serializer.serialize(model));
  }

  /** A draft is part of the model only until it is completed: taking back what insertDraft wrote removes it again. */
  @Test
  void draftIsTakenOutByRevert() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "message (aaaaaaa2) y=300 33333333 -> 44444444 \"other\"");
    String before = serializer.serialize(model);
    MessageModel_V001 draft = new MessageModel_V001(MessageKind_V001.MESSAGE, "11111111", "22222222");
    draft.id = "aaaaaaa9";

    SequenceModelEdits edits = solver.insertDraft(model, draft, 200);

    assertTrue(draft.isDraft);
    assertEquals(List.of("aaaaaaa1", "aaaaaaa9", "aaaaaaa2"), messageIds(model));
    edits.revert();
    assertEquals(before, serializer.serialize(model));
  }

  /** If the diagram can't be laid out after the change, the solver takes back what it wrote and the exception goes on. */
  @Test
  void failedCompletionTakesBackWhatTheSolverWrote() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "message (aaaaaaa2) 33333333 -> 44444444 \"other\"");
    MessageModel_V001 draft = new MessageModel_V001(MessageKind_V001.MESSAGE, "11111111", "22222222");
    draft.id = "aaaaaaa9";
    solver.insertDraft(model, draft, 120);

    assertThrows(IllegalArgumentException.class,
      () -> solver.completeInsertion(model, draft, () -> draft.toId = "99999999"));

    assertNull(message(model, "aaaaaaa2").y);
  }

  /** What a pushed message runs into moves down together, all by the same distance: the distances between the messages
   * below it stay as they were (user: no tight packing). */
  @Test
  void followersKeepTheirDistances() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "message (aaaaaaa2) y=200 11111111 -> 22222222 \"two\"\n"
      + "message (aaaaaaa3) y=260 11111111 -> 22222222 \"three\"\n"
      + "message (aaaaaaa4) 11111111 -> 22222222 \"four\"");
    double secondBefore = arrowY(model, "aaaaaaa2");
    double thirdBefore = arrowY(model, "aaaaaaa3");
    double fourthBefore = arrowY(model, "aaaaaaa4");

    solver.pushMessageDown(model, message(model, "aaaaaaa1"), 95);

    double shift = arrowY(model, "aaaaaaa2") - secondBefore;
    assertTrue(shift > 0);
    assertEquals(shift, arrowY(model, "aaaaaaa3") - thirdBefore, 0.001);
    assertEquals(shift, arrowY(model, "aaaaaaa4") - fourthBefore, 0.001);
  }

  /** A message which only has room to move down doesn't push anything. */
  @Test
  void roomBelowMeansNothingMoves() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "message (aaaaaaa2) y=300 11111111 -> 22222222 \"two\"\n"
      + "message (aaaaaaa3) 11111111 -> 22222222 \"three\"");
    double secondBefore = arrowY(model, "aaaaaaa2");
    double thirdBefore = arrowY(model, "aaaaaaa3");

    solver.pushMessageDown(model, message(model, "aaaaaaa1"), 50);

    assertEquals(secondBefore, arrowY(model, "aaaaaaa2"), 0.001);
    assertEquals(thirdBefore, arrowY(model, "aaaaaaa3"), 0.001);
  }
}
