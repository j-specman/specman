package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.editor.ElementIds;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class SequenceActivationCompleterTest {
  private static final String LIFELINES = "lifeline A (11111111)\nlifeline B (22222222)\nlifeline C (33333333)\n"
      + "lifeline D (44444444)\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();

  private SequenceDiagramModel_V001 completed(String elements) throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parser.parse("sequencediagram {\n" + LIFELINES + elements + "\n}");
    new SequenceActivationCompleter_V001(new ElementIds(new Random(7))).complete(model);
    return model;
  }

  private static ActivationModel_V001 activation(SequenceDiagramModel_V001 model, String lifelineId, String fromId) {
    return model.activations().stream()
        .filter(each -> each.lifelineId.equals(lifelineId) && fromId.equals(each.fromId)).findFirst().orElseThrow();
  }

  private static MessageModel_V001 message(SequenceDiagramModel_V001 model, String id) {
    return model.messages().stream().filter(each -> id.equals(each.id)).findFirst().orElseThrow();
  }

  /** A chain of calls with their returns: each callee has one bar from its call to its return, and every arrow end
   * hangs at the bar of the call stack. The caller which has no bar sends from none. */
  @Test
  void callsAndReturns() throws Exception {
    SequenceDiagramModel_V001 model = completed("message (aaaaaaa1) 11111111 -> 22222222 \"call\"\n"
        + "message (aaaaaaa2) 22222222 -> 33333333 \"ask\"\n"
        + "return (aaaaaaa3) 33333333 -> 22222222\n"
        + "return (aaaaaaa4) 22222222 -> 11111111");

    assertEquals(2, model.activations().size());
    ActivationModel_V001 atB = activation(model, "22222222", "aaaaaaa1");
    ActivationModel_V001 atC = activation(model, "33333333", "aaaaaaa2");
    assertEquals("aaaaaaa4", atB.toId);
    assertEquals("aaaaaaa3", atC.toId);
    assertNull(message(model, "aaaaaaa1").fromActivationId);
    assertEquals(atB.id, message(model, "aaaaaaa1").toActivationId);
    assertEquals(atB.id, message(model, "aaaaaaa2").fromActivationId);
    assertEquals(atC.id, message(model, "aaaaaaa2").toActivationId);
    assertEquals(atC.id, message(model, "aaaaaaa3").fromActivationId);
    assertEquals(atB.id, message(model, "aaaaaaa3").toActivationId);
    assertEquals(atB.id, message(model, "aaaaaaa4").fromActivationId);
    assertNull(message(model, "aaaaaaa4").toActivationId);
  }

  /** A call nobody answers keeps its bar until its caller sends something else: the caller was waiting for it. */
  @Test
  void unansweredCallEndsWhenCallerGoesOn() throws Exception {
    SequenceDiagramModel_V001 model = completed("message (aaaaaaa1) 11111111 -> 22222222\n"
        + "message (aaaaaaa2) 22222222 -> 33333333\n"
        + "message (aaaaaaa3) 11111111 -> 44444444");

    ActivationModel_V001 atB = activation(model, "22222222", "aaaaaaa1");
    assertEquals("aaaaaaa2", atB.toId);
    assertEquals(atB.id, message(model, "aaaaaaa2").fromActivationId);
    ActivationModel_V001 atC = activation(model, "33333333", "aaaaaaa2");
    assertEquals("aaaaaaa2", atC.toId);
    assertNotNull(activation(model, "44444444", "aaaaaaa3"));
  }

  /** A call to the own lifeline starts a short nested bar and leaves from the bar which runs; the next message of the
   * lifeline belongs to the outer bar again. */
  @Test
  void selfCallNestsShortBar() throws Exception {
    SequenceDiagramModel_V001 model = completed("message (aaaaaaa1) 11111111 -> 22222222\n"
        + "message (aaaaaaa2) 22222222 -> 22222222 \"check\"\n"
        + "return (aaaaaaa3) 22222222 -> 11111111");

    ActivationModel_V001 outer = activation(model, "22222222", "aaaaaaa1");
    ActivationModel_V001 nested = activation(model, "22222222", "aaaaaaa2");
    assertEquals("aaaaaaa2", nested.toId);
    assertEquals(outer.id, message(model, "aaaaaaa2").fromActivationId);
    assertEquals(nested.id, message(model, "aaaaaaa2").toActivationId);
    assertEquals(outer.id, message(model, "aaaaaaa3").fromActivationId);
  }

  /** An async message starts no bar where one runs, it arrives at that one; at a lifeline without one it gets a short bar. */
  @Test
  void asyncMeetsRunningBarOrGetsShortOne() throws Exception {
    SequenceDiagramModel_V001 model = completed("message (aaaaaaa1) 11111111 -> 22222222\n"
        + "async (aaaaaaa2) 33333333 -> 22222222\n"
        + "async (aaaaaaa5) 22222222 -> 44444444\n"
        + "return (aaaaaaa3) 22222222 -> 11111111");

    ActivationModel_V001 atB = activation(model, "22222222", "aaaaaaa1");
    assertEquals(atB.id, message(model, "aaaaaaa2").toActivationId);
    assertNull(message(model, "aaaaaaa2").fromActivationId);
    ActivationModel_V001 atD = activation(model, "44444444", "aaaaaaa5");
    assertEquals("aaaaaaa5", atD.toId);
    assertEquals(atD.id, message(model, "aaaaaaa5").toActivationId);
  }

  /** What the file says stays: an end which names its bar, and a bar which starts at the call. */
  @Test
  void givenBarsAndNamesStay() throws Exception {
    SequenceDiagramModel_V001 model = completed("message (aaaaaaa1) 11111111 -> 22222222 arrives(bbbbbbb1)\n"
        + "return (aaaaaaa2) 22222222 -> 11111111\n"
        + "activation (bbbbbbb1) 22222222 from aaaaaaa1");

    assertEquals(1, model.activations().size());
    assertNull(model.activations().get(0).toId);
    assertEquals("bbbbbbb1", message(model, "aaaaaaa1").toActivationId);
    assertEquals("bbbbbbb1", message(model, "aaaaaaa2").fromActivationId);
  }

  /** Messages without an ID get one when a bar needs to refer to them. */
  @Test
  void messagesGetIds() throws Exception {
    SequenceDiagramModel_V001 model = completed("message 11111111 -> 22222222\nreturn 22222222 -> 11111111");

    ActivationModel_V001 atB = model.activations().get(0);
    assertNotNull(atB.fromId);
    assertNotNull(atB.toId);
    assertEquals(List.of(atB.fromId, atB.toId), model.messages().stream().map(each -> each.id).toList());
  }

  /** Completing a completed diagram changes nothing. */
  @Test
  void completingTwiceChangesNothing() throws Exception {
    SequenceDiagramModel_V001 model = completed("message (aaaaaaa1) 11111111 -> 22222222\n"
        + "message (aaaaaaa2) 22222222 -> 22222222\n"
        + "async (aaaaaaa4) 22222222 -> 33333333\n"
        + "return (aaaaaaa3) 22222222 -> 11111111");
    SequenceDiagramSerializer_V001 serializer = new SequenceDiagramSerializer_V001();
    String once = serializer.serialize(model);

    new SequenceActivationCompleter_V001(new ElementIds(new Random(8))).complete(model);

    assertEquals(once, serializer.serialize(model));
  }
}
