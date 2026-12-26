package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SequenceAnchorLineResolutionTest {
  private static final String SOURCE = """
      sequencediagram {
          lifeline A (aaaaaaaa)
          lifeline B (bbbbbbbb) change(added, blue)
          message (11111111) aaaaaaaa -> bbbbbbbb "to the new one"
          note (22222222) "plain"
          note (33333333) change(added, blue) "added"
          anchor (a0000001) 22222222 -- aaaaaaaa
          anchor (a0000002) 22222222 -- 11111111
          anchor (a0000003) change(added, blue) 22222222 -- aaaaaaaa
          anchor (a0000004) 33333333 -- aaaaaaaa
          anchor (a0000005) change(removed, blue) 22222222 -- aaaaaaaa
          anchor (a0000006) change(added, pink) 22222222 -- aaaaaaaa
      }
      """;

  private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();
  private final SequenceElementDeleter_V001 deleter = new SequenceElementDeleter_V001();

  private static SequenceDiagramModel_V001 diagram() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(SOURCE);
  }

  private static AbstractElementModel_V001 element(SequenceDiagramModel_V001 model, String id) {
    return model.elements.stream().filter(element -> id.equals(element.id)).findFirst().orElseThrow();
  }

  private static List<String> lineIds(SequenceDiagramModel_V001 model) {
    return model.anchorLines().stream().map(line -> line.id).toList();
  }

  /** Accepting keeps a line which a change set added, without its mark, and drops one it removed. */
  @Test
  void ownMarksAccepted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    resolver.accept(model, "blue");

    assertEquals(List.of("a0000001", "a0000002", "a0000003", "a0000004", "a0000006"), lineIds(model));
    assertNull(element(model, "a0000003").change);
    assertEquals("pink", element(model, "a0000006").change.changeSet);
  }

  /** Rejecting drops what the change set added, and its lines go with the lifeline, message and note it added. */
  @Test
  void rejectedWithWhatTheyHangOn() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    resolver.reject(model, "blue");

    assertEquals(List.of("a0000001", "a0000005", "a0000006"), lineIds(model));
    assertNull(element(model, "a0000005").change);
  }

  /** A note which goes takes its lines along, however they are marked. */
  @Test
  void acceptedRemovedNoteTakesItsLines() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse("""
        sequencediagram {
            lifeline A (aaaaaaaa)
            note (22222222) change(removed, blue) "going"
            anchor (a0000001) 22222222 -- aaaaaaaa
        }
        """);

    resolver.accept(model, "blue");

    assertEquals(List.of(), lineIds(model));
  }

  /** Renaming a change set renames the marks of the lines. */
  @Test
  void renamed() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    new SequenceChangeSetRenamer_V001().rename(model, "blue", "green");

    assertEquals("green", element(model, "a0000003").change.changeSet);
    assertEquals("green", element(model, "a0000005").change.changeSet);
    assertEquals("pink", element(model, "a0000006").change.changeSet);
  }

  /** Without tracking, a note goes with its lines. */
  @Test
  void deletedNoteTakesItsLines() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "33333333"));

    assertEquals(List.of("a0000001", "a0000002", "a0000003", "a0000005", "a0000006"), lineIds(model));
  }

  /** Without tracking, a lifeline goes with its messages and the lines of the lifeline and of those messages. */
  @Test
  void deletedLifelineTakesMessagesAndLines() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "bbbbbbbb"));

    assertEquals(List.of("a0000001", "a0000003", "a0000004", "a0000005", "a0000006"), lineIds(model));
  }

  /** Without tracking, a line goes alone. */
  @Test
  void deletedLineAlone() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "a0000001"));

    assertEquals(List.of("a0000002", "a0000003", "a0000004", "a0000005", "a0000006"), lineIds(model));
  }

  /** Tracked, the lines of a deleted note are marked as removed, except those which a change set added: they go at
   * once. Those already marked stay as they are. */
  @Test
  void trackedNoteMarksItsLines() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = diagram();

    deleter.delete(model, element(model, "22222222"), "blue");

    assertEquals(List.of("a0000001", "a0000002", "a0000004", "a0000005"), lineIds(model));
    assertEquals("blue", element(model, "a0000001").change.changeSet);
    assertEquals("blue", element(model, "a0000002").change.changeSet);
    assertEquals("blue", element(model, "a0000005").change.changeSet);
    assertNull(element(model, "a0000004").change);
    assertEquals("blue", element(model, "22222222").change.changeSet);
  }
}
