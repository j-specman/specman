package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A box of a sequence diagram is tracked like a note: its creation, its deletion and the change of its text. */
class SeqBoxChangeTest {
  private static final String MARKED = """
      sequencediagram {
          lifeline A (aaaaaaaa)
          box (b0000001) at(0, 0) size(100, 50) "plain"
          box (b0000002) change(added, blue) at(0, 0) size(100, 50) "added"
          box (b0000003) change(removed, blue) at(0, 0) size(100, 50) "removed"
          box (b0000004) change(added, pink) at(0, 0) size(100, 50) "other set"
          box (b0000005) at(0, 0) size(100, 50) "new text" was(blue, "old text")
      }
      """;

  private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();

  private static SequenceDiagramModel_V001 marked() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(MARKED);
  }

  private static List<String> ids(SequenceDiagramModel_V001 model) {
    return model.freeBoxes().stream().map(box -> box.id).toList();
  }

  private static BoxModel_V001 box(SequenceDiagramModel_V001 model, String id) {
    return model.freeBoxes().stream().filter(box -> id.equals(box.id)).findFirst().orElseThrow();
  }

  /** Accepting keeps an added box, drops a removed one, keeps a new text and leaves other change sets alone. */
  @Test
  void accepted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.accept(model, "blue");

    assertEquals(List.of("b0000001", "b0000002", "b0000004", "b0000005"), ids(model));
    assertNull(box(model, "b0000002").change);
    assertEquals("pink", box(model, "b0000004").change.changeSet);
    assertEquals("new text", box(model, "b0000005").text);
    assertNull(box(model, "b0000005").textChange);
  }

  /** Rejecting drops an added box, keeps a removed one without its mark and brings the old text back. */
  @Test
  void rejected() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    resolver.reject(model, "blue");

    assertEquals(List.of("b0000001", "b0000003", "b0000004", "b0000005"), ids(model));
    assertNull(box(model, "b0000003").change);
    assertEquals("old text", box(model, "b0000005").text);
    assertNull(box(model, "b0000005").textChange);
  }

  /** Renaming a change set renames the marks of the boxes and of their texts. */
  @Test
  void renamed() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    new SequenceChangeSetRenamer_V001().rename(model, "blue", "green");

    assertEquals("green", box(model, "b0000002").change.changeSet);
    assertEquals("green", box(model, "b0000003").change.changeSet);
    assertEquals("green", box(model, "b0000005").textChange.changeSet);
    assertEquals("pink", box(model, "b0000004").change.changeSet);
  }

  /** The host renames the marks in the source text, boxes included. */
  @Test
  void renamedInSource() throws SequenceDiagramParseException {
    String source = new SequenceSourceMarks_V001().renamed(MARKED, "blue", "green");

    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(source);
    assertEquals("green", box(model, "b0000002").change.changeSet);
    assertEquals("green", box(model, "b0000005").textChange.changeSet);
  }

  /** Without tracking a box is gone. */
  @Test
  void deleted() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    new SequenceElementDeleter_V001().delete(model, box(model, "b0000001"));

    assertEquals(List.of("b0000002", "b0000003", "b0000004", "b0000005"), ids(model));
  }

  /** With tracking a box which a change set added is gone at once, any other is marked as removed. */
  @Test
  void deletedWhileTracking() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();
    SequenceElementDeleter_V001 deleter = new SequenceElementDeleter_V001();

    deleter.delete(model, box(model, "b0000002"), "blue");
    deleter.delete(model, box(model, "b0000001"), "blue");

    assertEquals(List.of("b0000001", "b0000003", "b0000004", "b0000005"), ids(model));
    assertTrue(box(model, "b0000001").isRemoved());
    assertEquals("blue", box(model, "b0000001").change.changeSet);
  }

  /** A box doesn't hang on a lifeline: deleting the lifeline leaves the boxes. */
  @Test
  void boxesStayWhenALifelineGoes() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = marked();

    new SequenceElementDeleter_V001().delete(model, model.lifelines().get(0));

    assertEquals(5, model.freeBoxes().size());
  }
}
