package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class SequenceNoteTextTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n"
    + "  note (aaaaaaa1) at(100, 100) width=100 \"plain\"\n"
    + "  note (aaaaaaa2) change(added, yellow) at(300, 100) width=100 \"added\"\n"
    + "  note (aaaaaaa3) change(removed, yellow) at(500, 100) width=100 \"removed\"\n}";
  private static final Point2D IN_PLAIN = new Point2D.Double(110, 110);
  private static final Point2D IN_ADDED = new Point2D.Double(310, 110);
  private static final Point2D IN_REMOVED = new Point2D.Double(510, 110);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private SequenceDiagramEditing editing() throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(SOURCE, host);
  }

  private static SequenceNoteModel_V001 note(SequenceDiagramEditing editing, String id)
      throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 diagram = new SequenceDiagramParser_V001().parse(editing.source());
    return diagram.notes().stream().filter(note -> id.equals(note.id)).findFirst().orElseThrow();
  }

  /** The text of a note can be edited where its box is, but not if a change set has removed it. */
  @Test
  void editableWhereTheBoxIs() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    assertEquals("aaaaaaa1", editing.editableNoteAt(IN_PLAIN, 4).note.id);
    assertEquals("aaaaaaa2", editing.editableNoteAt(IN_ADDED, 4).note.id);
    assertNull(editing.editableNoteAt(IN_REMOVED, 4));
    assertNull(editing.editableNoteAt(new Point2D.Double(900, 900), 4));
  }

  /** A new text is one operation which can be undone. */
  @Test
  void textChanged() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    editing.setNoteText(editing.editableNoteAt(IN_PLAIN, 4).note, "new\ntext");

    assertEquals("new\ntext", note(editing, "aaaaaaa1").text);
    assertNull(note(editing, "aaaaaaa1").textChange);
    assertEquals(1, host.reportedCount());

    editing.undo();

    assertEquals(SOURCE, editing.source());
  }

  /** The same text and the empty text are no operation: a note can't lose its text. */
  @Test
  void sameOrEmptyTextChangesNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    SequenceNoteModel_V001 plain = editing.editableNoteAt(IN_PLAIN, 4).note;

    editing.setNoteText(plain, "plain");
    editing.setNoteText(plain, "");

    assertEquals(0, host.reportedCount());
    assertEquals(SOURCE, editing.source());
  }

  /** While changes are tracked a changed text keeps the old one as backup, and a note which a change set added is
   * changed without a mark. */
  @Test
  void textMarkedInChangeMode() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = editing();

    editing.setNoteText(editing.editableNoteAt(IN_PLAIN, 4).note, "changed");
    editing.setNoteText(editing.editableNoteAt(IN_ADDED, 4).note, "changed too");

    assertEquals("changed", note(editing, "aaaaaaa1").text);
    assertEquals("plain", note(editing, "aaaaaaa1").textChange.backup);
    assertEquals("yellow", note(editing, "aaaaaaa1").textChange.changeSet);
    assertEquals("changed too", note(editing, "aaaaaaa2").text);
    assertNull(note(editing, "aaaaaaa2").textChange);
    assertNotNull(note(editing, "aaaaaaa2").change);
  }
}
