package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceNoteResolutionTest {
  private static final String MARKED = """
      sequencediagram {
          lifeline A (aaaaaaaa)
          note (11111111) "plain"
          note (22222222) change(added, blue) at(10, 20) "added"
          note (33333333) change(removed, blue) "removed"
          note (44444444) change(added, pink) "other set"
          note (55555555) "new text" was(blue, "old text")
      }
      """;

  private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();

  private static SequenceDiagramModel_V001 marked() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(MARKED);
  }

  private static List<String> ids(SequenceDiagramModel_V001 model) {
    return model.notes().stream().map(note -> note.id).toList();
  }

  private static SequenceNoteModel_V001 note(SequenceDiagramModel_V001 model, String id) {
    return model.notes().stream().filter(note -> id.equals(note.id)).findFirst().orElseThrow();
  }

  /** Accepting keeps an added note, drops a removed one, keeps a new text and leaves other change sets alone. */
  @Test
  void accepted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.accept(model, "blue");

    assertEquals(List.of("11111111", "22222222", "44444444", "55555555"), ids(model));
    assertNull(note(model, "22222222").change);
    assertEquals("pink", note(model, "44444444").change.changeSet);
    assertEquals("new text", note(model, "55555555").text);
    assertNull(note(model, "55555555").textChange);
  }

  /** Rejecting drops an added note, keeps a removed one without its mark and brings the old text back. */
  @Test
  void rejected() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.reject(model, "blue");

    assertEquals(List.of("11111111", "33333333", "44444444", "55555555"), ids(model));
    assertNull(note(model, "33333333").change);
    assertEquals("old text", note(model, "55555555").text);
    assertNull(note(model, "55555555").textChange);
  }

  /** Renaming a change set renames the marks of the notes and of their texts. */
  @Test
  void renamed() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    new SequenceChangeSetRenamer_V001().rename(model, "blue", "green");

    assertEquals("green", note(model, "22222222").change.changeSet);
    assertEquals("green", note(model, "33333333").change.changeSet);
    assertEquals("green", note(model, "55555555").textChange.changeSet);
    assertEquals("pink", note(model, "44444444").change.changeSet);
  }

  /** Without tracking a note is gone. */
  @Test
  void deleted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    new SequenceElementDeleter_V001().delete(model, note(model, "11111111"));

    assertEquals(List.of("22222222", "33333333", "44444444", "55555555"), ids(model));
  }

  /** With tracking a note which a change set added is gone at once, any other is marked as removed. */
  @Test
  void deletedWhileTracking() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();
    SequenceElementDeleter_V001 deleter = new SequenceElementDeleter_V001();

    deleter.delete(model, note(model, "22222222"), "blue");
    deleter.delete(model, note(model, "11111111"), "blue");

    assertEquals(List.of("11111111", "33333333", "44444444", "55555555"), ids(model));
    AbstractElementModel_V001 removed = note(model, "11111111");
    assertTrue(removed.isRemoved());
    assertEquals("blue", removed.change.changeSet);
  }
}
