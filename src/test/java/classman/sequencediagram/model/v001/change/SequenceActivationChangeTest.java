package classman.sequencediagram.model.v001.change;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceActivationChangeTest {
  private static final String SOURCE = """
      sequencediagram {
          lifeline A (aaaaaaaa)
          lifeline B (bbbbbbbb)
          message (11111111) aaaaaaaa -> bbbbbbbb "call"
          return (22222222) bbbbbbbb -> aaaaaaaa "ok"
          activation (33333333) bbbbbbbb from 11111111 to 22222222
          activation (44444444) aaaaaaaa from 11111111
      }
      """;

  private final SequenceElementDeleter_V001 deleter = new SequenceElementDeleter_V001();
  private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();

  private static SequenceDiagramModel_V001 diagram() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(SOURCE);
  }

  private static AbstractElementModel_V001 element(SequenceDiagramModel_V001 model, String id) {
    return model.elements.stream().filter(element -> id.equals(element.id)).findFirst().orElseThrow();
  }

  private static List<String> ids(SequenceDiagramModel_V001 model) {
    return model.elements.stream().map(element -> element.id).toList();
  }

  /** Without tracking, an activation goes with the message which starts it and with the one which ends it. */
  @Test
  void goesWithItsMessages() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 endDeleted = diagram();
    SequenceDiagramModel_V001 startDeleted = diagram();

    deleter.delete(endDeleted, element(endDeleted, "22222222"));
    deleter.delete(startDeleted, element(startDeleted, "11111111"));

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "11111111", "44444444"), ids(endDeleted));
    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "22222222"), ids(startDeleted));
  }

  /** Without tracking, an activation goes with its lifeline, the other one stays. */
  @Test
  void goesWithItsLifeline() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "bbbbbbbb"));

    assertEquals(List.of("aaaaaaaa"), ids(model));
  }

  /** Deleting an activation leaves its lifeline and messages alone. */
  @Test
  void deletedAlone() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "33333333"));

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "11111111", "22222222", "44444444"), ids(model));
  }

  /** Tracked, the activation is marked as removed with its message, and accepting or rejecting treats them alike. */
  @Test
  void trackedWithItsMessage() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 marked = diagram();
    deleter.delete(marked, element(marked, "22222222"), "blue");
    SequenceDiagramModel_V001 accepted = diagram();
    deleter.delete(accepted, element(accepted, "22222222"), "blue");

    assertTrue(element(marked, "33333333").isRemoved());
    assertEquals("blue", element(marked, "33333333").change.changeSet);
    resolver.accept(accepted, "blue");
    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "11111111", "44444444"), ids(accepted));
    resolver.reject(marked, "blue");
    assertEquals(ids(diagram()), ids(marked));
    assertFalse(element(marked, "33333333").isRemoved());
  }

  /** Tracked, a message which a change set has added goes right away, and its activation with it. */
  @Test
  void trackedAddedMessage() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(SOURCE.replace(
        "message (11111111)", "message (11111111) change(added, pink)"));

    deleter.delete(model, element(model, "11111111"), "blue");

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "22222222"), ids(model));
  }

  /** Rejecting the change set which added a message takes the activation along, which the change set didn't mark. */
  @Test
  void rejectedAddedMessage() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(SOURCE.replace(
        "message (11111111)", "message (11111111) change(added, pink)"));

    resolver.reject(model, "pink");

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "22222222"), ids(model));
  }

  /** A message end which named a bar that goes hangs at the derived bar again, one which named a bar that stays keeps it. */
  @Test
  void messageEndForgetsAGoneActivation() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(SOURCE.replace(
        "return (22222222) bbbbbbbb -> aaaaaaaa \"ok\"", "return (22222222) bbbbbbbb -> aaaaaaaa \"ok\""
        + " leaves(33333333) arrives(44444444)").replace("activation (33333333)", "activation (33333333) change(removed, blue)"));

    resolver.accept(model, "blue");

    MessageModel_V001 returned = model.messages().get(1);
    assertNull(returned.fromActivationId);
    assertEquals("44444444", returned.toActivationId);
  }
}
