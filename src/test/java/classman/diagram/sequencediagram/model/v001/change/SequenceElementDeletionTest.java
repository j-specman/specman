package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SequenceElementDeletionTest {
  private static final String SOURCE = """
      sequencediagram {
          lifeline A (aaaaaaaa) at(100)
          lifeline B (bbbbbbbb) at(250)
          lifeline C (cccccccc) change(added, pink)
          message (11111111) aaaaaaaa -> bbbbbbbb "a to b"
          message (22222222) bbbbbbbb -> cccccccc "b to c"
          message (33333333) change(added, pink) aaaaaaaa -> bbbbbbbb "added a to b"
          return (44444444) bbbbbbbb -> aaaaaaaa "back"
      }
      """;

  private final SequenceElementDeleter_V001 deleter = new SequenceElementDeleter_V001();

  private static SequenceDiagramModel_V001 diagram() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(SOURCE);
  }

  private static AbstractElementModel_V001 element(SequenceDiagramModel_V001 model, String id) {
    return model.elements.stream().filter(element -> id.equals(element.id)).findFirst().orElseThrow();
  }

  private static List<String> ids(SequenceDiagramModel_V001 model) {
    return model.elements.stream().map(element -> element.id).toList();
  }

  private static String removedBy(AbstractElementModel_V001 element) {
    return element.isRemoved() ? element.change.changeSet : null;
  }

  /** Without tracking, a lifeline goes with the messages which start or end at it. */
  @Test
  void lifelineWithItsMessages() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "bbbbbbbb"));

    assertEquals(List.of("aaaaaaaa", "cccccccc"), ids(model));
  }

  /** A lost or found message hangs on its one lifeline and goes with it, the others stay. */
  @Test
  void lifelineWithItsLostAndFoundMessages() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse("""
        sequencediagram {
            lifeline A (aaaaaaaa)
            lifeline B (bbbbbbbb)
            message (11111111) aaaaaaaa -> lost
            message (22222222) found -> aaaaaaaa
            message (33333333) bbbbbbbb -> lost
        }
        """);

    deleter.delete(model, element(model, "aaaaaaaa"));

    assertEquals(List.of("bbbbbbbb", "33333333"), ids(model));
  }

  /** Without tracking, a message goes alone. */
  @Test
  void messageAlone() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "44444444"));

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "cccccccc", "11111111", "22222222", "33333333"), ids(model));
  }

  /** Tracked, a lifeline and its messages are marked as removed, except the messages which a change set has added: they
   * go right away. The rest is left alone. */
  @Test
  void trackedLifelineMarked() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "aaaaaaaa"), "blue");

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "cccccccc", "11111111", "22222222", "44444444"), ids(model));
    assertEquals("blue", removedBy(element(model, "aaaaaaaa")));
    assertEquals("blue", removedBy(element(model, "11111111")));
    assertEquals("blue", removedBy(element(model, "44444444")));
    assertNull(removedBy(element(model, "bbbbbbbb")));
    assertNull(removedBy(element(model, "22222222")));
  }

  /** Tracked, a message which a change set has added is removed right away, a plain one is marked. */
  @Test
  void trackedMessage() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "33333333"), "blue");
    deleter.delete(model, element(model, "44444444"), "blue");

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "cccccccc", "11111111", "22222222", "44444444"), ids(model));
    assertEquals("blue", removedBy(element(model, "44444444")));
  }

  /** Tracked, a lifeline which a change set has added goes right away with all its messages, the other messages stay. */
  @Test
  void trackedAddedLifeline() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "cccccccc"), "blue");

    assertEquals(List.of("aaaaaaaa", "bbbbbbbb", "11111111", "33333333", "44444444"), ids(model));
    assertEquals(ChangeType_V001.ADDED, element(model, "33333333").change.type);
  }

  /** Tracked, what is marked as removed by another change set keeps that mark. */
  @Test
  void trackedAlreadyRemoved() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();
    deleter.delete(model, element(model, "11111111"), "pink");

    deleter.delete(model, element(model, "aaaaaaaa"), "blue");

    assertEquals("pink", removedBy(element(model, "11111111")));
    assertEquals("blue", removedBy(element(model, "44444444")));
  }

  /** Rejecting a tracked deletion brings back the diagram as it was. */
  @Test
  void trackedDeletionRejected() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();
    deleter.delete(model, element(model, "33333333"));
    String before = new SequenceDiagramSerializer_V001().serialize(model);
    deleter.delete(model, element(model, "bbbbbbbb"), "blue");

    new SequenceChangeResolver_V001().reject(model, "blue");

    assertEquals(before, new SequenceDiagramSerializer_V001().serialize(model));
  }

  /** Accepting a tracked deletion removes the lifeline with its messages. */
  @Test
  void trackedDeletionAccepted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();
    deleter.delete(model, element(model, "bbbbbbbb"), "blue");

    new SequenceChangeResolver_V001().accept(model, "blue");

    assertEquals(List.of("aaaaaaaa", "cccccccc"), ids(model));
  }
}
