package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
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

  /** Without tracking, a bar goes with its starting message only if no other message is linked with it: here the return
   * is, so the bar stays and the return starts it now. The open bar of the caller has no other message and goes. */
  @Test
  void goesWithItsStartingMessageOnly() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 endDeleted = diagram();
    SequenceDiagramModel_V001 startDeleted = diagram();

    deleter.delete(endDeleted, element(endDeleted, "22222222"));
    deleter.delete(startDeleted, element(startDeleted, "11111111"));

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "11111111", "33333333", "44444444"), ids(endDeleted));
    assertEquals("11111111", ((ActivationModel_V001) element(endDeleted, "33333333")).toId);
    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "22222222", "33333333"), ids(startDeleted));
    assertEquals("22222222", ((ActivationModel_V001) element(startDeleted, "33333333")).fromId);
  }

  private static final String LONG_BAR = """
      sequencediagram {
        lifeline A (aaaaaaaa)
        lifeline B (bbbbbbbb)
        lifeline C (cccccccc)
        message (11111111) aaaaaaaa -> bbbbbbbb leaves(55555555) arrives(33333333)
        message (22222222) bbbbbbbb -> cccccccc leaves(33333333) arrives(44444444)
        return (66666666) bbbbbbbb -> aaaaaaaa leaves(33333333)
        activation (55555555) aaaaaaaa from 11111111 to 11111111
        activation (33333333) bbbbbbbb from 11111111 to 66666666
        activation (44444444) cccccccc from 22222222 to 22222222
      }
      """;

  /** The call which started a long bar is deleted: the next message of the bar starts it now, and what the other messages
   * started stays. */
  @Test
  void nextMessageStartsTheLongBar() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(LONG_BAR);

    deleter.delete(model, element(model, "11111111"));

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "cccccccc", "22222222", "66666666", "33333333", "44444444"),
        ids(model));
    assertEquals("22222222", ((ActivationModel_V001) element(model, "33333333")).fromId);
  }

  /** The messages of a deleted fragment don't take bars along which other messages outside of it are linked with. */
  @Test
  void fragmentDeletionKeepsWhatIsOutside() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse("""
        sequencediagram {
          lifeline A (aaaaaaaa)
          lifeline B (bbbbbbbb)
          fragment (fffffff1) alt { operand { message (11111111) aaaaaaaa -> bbbbbbbb leaves(55555555) arrives(33333333) } }
          return (22222222) bbbbbbbb -> aaaaaaaa leaves(33333333)
          activation (55555555) aaaaaaaa from 11111111 to 11111111
          activation (33333333) bbbbbbbb from 11111111 to 22222222
        }
        """);

    deleter.delete(model, element(model, "fffffff1"));

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "22222222", "33333333"), ids(model));
    assertEquals("22222222", ((ActivationModel_V001) element(model, "33333333")).fromId);
  }

  /** A bar ends at the last message which hangs at it by name and stays, not at the first, nor at the starting one. */
  @Test
  void endsAtTheLastMessageWhichStays() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse("""
        sequencediagram {
          lifeline A (aaaaaaaa)
          lifeline B (bbbbbbbb)
          message (11111111) aaaaaaaa -> bbbbbbbb arrives(33333333)
          async (55555555) bbbbbbbb -> aaaaaaaa leaves(33333333)
          return (22222222) bbbbbbbb -> aaaaaaaa leaves(33333333)
          activation (33333333) bbbbbbbb from 11111111 to 22222222 extend=20
        }
        """);

    deleter.delete(model, element(model, "22222222"));

    ActivationModel_V001 bar = (ActivationModel_V001) element(model, "33333333");
    assertEquals("55555555", bar.toId);
    assertEquals(0, bar.extension);
  }

  /** Without tracking, an activation goes with its lifeline, the other one stays. */
  @Test
  void goesWithItsLifeline() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "bbbbbbbb"));

    assertEquals(List.of("aaaaaaaa"), ids(model));
  }

  /** Deleting a bar takes the messages linked with it along, and the bars which those start (rule 13). Here the call and the
   * return are linked with the bar, and the call also started the open bar of the caller, which has no other message. */
  @Test
  void barTakesItsMessagesAlong() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "33333333"));

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb"), ids(model));
  }

  private static final String THREE_LIFELINES = """
      sequencediagram {
        lifeline A (aaaaaaaa)
        lifeline B (bbbbbbbb)
        lifeline C (cccccccc)
        message (11111111) aaaaaaaa -> bbbbbbbb leaves(33333333) arrives(44444444)
        async (22222222) aaaaaaaa -> cccccccc leaves(33333333)
        activation (33333333) aaaaaaaa from 11111111 to 22222222
        activation (44444444) bbbbbbbb from 11111111 to 11111111
      }
      """;

  /** A bar which a message starts at its departure stays if other messages are linked with it: the topmost remaining one
   * starts it now (rule 16). The bar which the message starts at its arrival goes (rule 15). */
  @Test
  void departureBarStaysWithRemainingMessage() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(THREE_LIFELINES);

    deleter.delete(model, element(model, "11111111"));

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "cccccccc", "22222222", "33333333"), ids(model));
    assertEquals("22222222", ((ActivationModel_V001) element(model, "33333333")).fromId);
  }

  /** A bar which a message starts at its departure goes if no other message is linked with it. */
  @Test
  void departureBarGoesWithoutOtherMessages() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse("""
        sequencediagram {
          lifeline A (aaaaaaaa)
          lifeline B (bbbbbbbb)
          message (11111111) aaaaaaaa -> bbbbbbbb leaves(33333333) arrives(44444444)
          activation (33333333) aaaaaaaa from 11111111 to 11111111
          activation (44444444) bbbbbbbb from 11111111 to 11111111
        }
        """);

    deleter.delete(model, element(model, "11111111"));

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb"), ids(model));
  }

  /** A message which ends a bar but doesn't start it only shortens it, here to the message which starts it. */
  @Test
  void endMessageOfADepartureBarShortensIt() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(THREE_LIFELINES);

    deleter.delete(model, element(model, "22222222"));

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "cccccccc", "11111111", "33333333", "44444444"), ids(model));
    assertEquals("11111111", ((ActivationModel_V001) element(model, "33333333")).toId);
  }

  /** The deletion runs down the chain of starting messages: the message of a deleted bar which starts another bar takes
   * that one along, with its messages. */
  @Test
  void deletionRunsDownTheChain() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse("""
        sequencediagram {
          lifeline A (aaaaaaaa)
          lifeline B (bbbbbbbb)
          lifeline C (cccccccc)
          message (11111111) aaaaaaaa -> bbbbbbbb leaves(55555555) arrives(33333333)
          message (22222222) bbbbbbbb -> cccccccc leaves(33333333) arrives(44444444)
          activation (55555555) aaaaaaaa from 11111111 to 11111111
          activation (33333333) bbbbbbbb from 11111111 to 22222222
          activation (44444444) cccccccc from 22222222 to 22222222
        }
        """);

    deleter.delete(model, element(model, "33333333"));

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "cccccccc"), ids(model));
  }

  /** Tracked, the bar which stays isn't marked as removed; accepting lets the remaining message start it, rejecting
   * changes nothing. */
  @Test
  void trackedDepartureBarStays() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 marked = new SequenceDiagramParser_V001().parse(THREE_LIFELINES);
    SequenceDiagramModel_V001 accepted = new SequenceDiagramParser_V001().parse(THREE_LIFELINES);
    deleter.delete(marked, element(marked, "11111111"), "blue");
    deleter.delete(accepted, element(accepted, "11111111"), "blue");

    assertFalse(element(marked, "33333333").isRemoved());
    assertTrue(element(marked, "44444444").isRemoved());
    resolver.accept(accepted, "blue");
    assertEquals("22222222", ((ActivationModel_V001) element(accepted, "33333333")).fromId);
    resolver.reject(marked, "blue");
    assertEquals(ids(new SequenceDiagramParser_V001().parse(THREE_LIFELINES)), ids(marked));
    assertEquals("11111111", ((ActivationModel_V001) element(marked, "33333333")).fromId);
  }

  /** Tracked, the open bar of the caller which nothing else is linked with is marked as removed with the call, the bar of the
   * callee is not; accepting lets the return start it, rejecting changes nothing. */
  @Test
  void trackedWithItsStartingMessage() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 marked = diagram();
    deleter.delete(marked, element(marked, "11111111"), "blue");
    SequenceDiagramModel_V001 accepted = diagram();
    deleter.delete(accepted, element(accepted, "11111111"), "blue");

    assertTrue(element(marked, "44444444").isRemoved());
    assertEquals("blue", element(marked, "44444444").change.changeSet);
    assertFalse(element(marked, "33333333").isRemoved());
    resolver.accept(accepted, "blue");
    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "22222222", "33333333"), ids(accepted));
    assertEquals("22222222", ((ActivationModel_V001) element(accepted, "33333333")).fromId);
    resolver.reject(marked, "blue");
    assertEquals(ids(diagram()), ids(marked));
    assertFalse(element(marked, "44444444").isRemoved());
    assertEquals("11111111", ((ActivationModel_V001) element(marked, "33333333")).fromId);
  }

  /** Tracked, the bar of a message which is marked as removed is no part of the change; accepting shortens it. */
  @Test
  void trackedEndMessageKeepsTheBar() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 marked = diagram();
    deleter.delete(marked, element(marked, "22222222"), "blue");
    SequenceDiagramModel_V001 accepted = diagram();
    deleter.delete(accepted, element(accepted, "22222222"), "blue");

    assertFalse(element(marked, "33333333").isRemoved());
    resolver.accept(accepted, "blue");
    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "11111111", "33333333", "44444444"), ids(accepted));
    assertEquals("11111111", ((ActivationModel_V001) element(accepted, "33333333")).toId);
    resolver.reject(marked, "blue");
    assertEquals(ids(diagram()), ids(marked));
    assertEquals("22222222", ((ActivationModel_V001) element(marked, "33333333")).toId);
  }

  /** Tracked, a message which a change set has added goes right away; the bar of the return stays and the return starts it
   * now, the open bar which nothing else is linked with goes. */
  @Test
  void trackedAddedMessage() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(SOURCE.replace(
        "message (11111111)", "message (11111111) change(added, pink)"));

    deleter.delete(model, element(model, "11111111"), "blue");

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "22222222", "33333333"), ids(model));
  }

  /** Rejecting the change set which added a message treats the bars which it started like deleting it: they stay if other
   * messages are linked with them. */
  @Test
  void rejectedAddedMessage() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(SOURCE.replace(
        "message (11111111)", "message (11111111) change(added, pink)"));

    resolver.reject(model, "pink");

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "22222222", "33333333"), ids(model));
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
