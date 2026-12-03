package classman.sequencediagram.editor.push;

import classman.common.render.FixedTextMeasurer;
import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import classman.sequencediagram.render.SequenceDiagramLayouter;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What pushing a bar or a message up does: nothing is pulled along, and the first obstacle stops it. */
class PushUpTest {
  private static final String LIFELINES = "lifeline A (11111111)\nlifeline B (22222222)\nlifeline C (33333333)\n"
    + "lifeline D (44444444)\n";
  private static final double ONE_UNIT = 1;
  private static final int FAR = 10000;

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

  /** The first message of a diagram stands at the row directly below the heads, wherever it was put. */
  @Test
  void firstRowBelowTheHeads() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=300 11111111 -> 22222222 \"one\"");
    double firstRow = arrowY(modelOf("message (aaaaaaa1) 11111111 -> 22222222 \"one\""), "aaaaaaa1");

    assertEquals(300 - firstRow, solver.upwardLimitOfMessage(model, message(model, "aaaaaaa1")), ONE_UNIT);
    solver.pushMessageUp(model, message(model, "aaaaaaa1"), FAR);

    assertEquals(firstRow, arrowY(model, "aaaaaaa1"), ONE_UNIT);
  }

  /** A message stops at the row of the message before it on its lifeline, which stays. */
  @Test
  void stopsBelowRelatedMessage() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "message (aaaaaaa2) y=300 22222222 -> 33333333 \"two\"");
    double nextRow = arrowY(modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "message (aaaaaaa2) y=1 22222222 -> 33333333 \"two\""), "aaaaaaa2");

    solver.pushMessageUp(model, message(model, "aaaaaaa2"), FAR);

    assertEquals(nextRow, arrowY(model, "aaaaaaa2"), ONE_UNIT);
    assertEquals(100, arrowY(model, "aaaaaaa1"), ONE_UNIT);
    assertEquals(List.of("aaaaaaa1", "aaaaaaa2"), messageIds(model));
  }

  /** A message with no lifeline in common passes the one before it, which stays where it is, and comes in front of it in
   * the source. */
  @Test
  void passesUnrelatedMessage() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=200 33333333 -> 44444444 \"other\"\n"
      + "message (aaaaaaa2) y=400 11111111 -> 22222222 \"mine\"");
    double firstRow = arrowY(modelOf("message (aaaaaaa2) 11111111 -> 22222222 \"mine\""), "aaaaaaa2");

    solver.pushMessageUp(model, message(model, "aaaaaaa2"), FAR);

    assertEquals(List.of("aaaaaaa2", "aaaaaaa1"), messageIds(model));
    assertEquals(firstRow, arrowY(model, "aaaaaaa2"), ONE_UNIT);
    assertEquals(200, arrowY(model, "aaaaaaa1"), ONE_UNIT);
  }

  /** The distance is only as far as the mouse goes, when that is less than the limit. */
  @Test
  void movesByTheDistance() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=300 11111111 -> 22222222 \"one\"");

    solver.pushMessageUp(model, message(model, "aaaaaaa1"), 40);

    assertEquals(260, arrowY(model, "aaaaaaa1"), ONE_UNIT);
  }

  /** A bar moves up with its call and its return; the message below it, which used to follow the return, stays. Nothing
   * is pulled along from the other end. */
  @Test
  void barMovesUpAlone() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 22222222 \"start\"\n"
      + "message (aaaaaaa2) y=300 11111111 -> 33333333 \"call\"\n"
      + "return (aaaaaaa3) y=400 33333333 -> 11111111\n"
      + "message (aaaaaaa4) 22222222 -> 33333333 \"next\"\n"
      + "activation (bbbbbbb1) 33333333 from aaaaaaa2 to aaaaaaa3");
    double nextBefore = arrowY(model, "aaaaaaa4");

    solver.pushBarUp(model, activation(model, "bbbbbbb1"), 60);

    assertEquals(240, arrowY(model, "aaaaaaa2"), ONE_UNIT);
    assertEquals(340, arrowY(model, "aaaaaaa3"), ONE_UNIT);
    assertEquals(100, arrowY(model, "aaaaaaa1"), ONE_UNIT);
    assertEquals(nextBefore, arrowY(model, "aaaaaaa4"), ONE_UNIT);
  }

  /** The group moves as a whole, so the one with the least room decides: the call may not go above the row of the
   * message before it, and the return, far below, goes up by as much as the call. */
  @Test
  void groupStopsAtItsFirstObstacle() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 11111111 -> 33333333 \"start\"\n"
      + "message (aaaaaaa2) y=200 11111111 -> 22222222 \"call\"\n"
      + "return (aaaaaaa3) y=500 22222222 -> 11111111\n"
      + "activation (bbbbbbb1) 22222222 from aaaaaaa2 to aaaaaaa3");
    double callRow = arrowY(modelOf("message (aaaaaaa1) y=100 11111111 -> 33333333 \"start\"\n"
      + "message (aaaaaaa2) y=1 11111111 -> 22222222 \"call\""), "aaaaaaa2");

    solver.pushBarUp(model, activation(model, "bbbbbbb1"), FAR);

    assertEquals(callRow, arrowY(model, "aaaaaaa2"), ONE_UNIT);
    assertEquals(500 - (200 - callRow), arrowY(model, "aaaaaaa3"), ONE_UNIT);
  }

  /** Asking for the limit changes nothing, and the push is taken back like the other one. */
  @Test
  void limitIsReadOnlyAndPushCanBeReverted() throws Exception {
    SequenceDiagramModel_V001 model = modelOf("message (aaaaaaa1) y=100 33333333 -> 44444444 \"other\"\n"
      + "message (aaaaaaa2) y=300 11111111 -> 22222222 \"mine\"");
    String before = serializer.serialize(model);

    solver.upwardLimitOfMessage(model, message(model, "aaaaaaa2"));
    assertEquals(before, serializer.serialize(model));
    SequenceModelEdits edits = solver.pushMessageUp(model, message(model, "aaaaaaa2"), FAR);
    assertTrue(!serializer.serialize(model).equals(before));
    edits.revert();

    assertEquals(before, serializer.serialize(model));
  }
}
