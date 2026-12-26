package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.NoteArea;
import org.junit.jupiter.api.Test;

import static classman.diagram.sequencediagram.editor.SequenceSelectingTest.THREE_LIFELINES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceNoteCreationTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(THREE_LIFELINES);

  private SequenceDiagramEditing editing() throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(THREE_LIFELINES, host);
  }

  private static SequenceDiagramModel_V001 parsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  /** A new note is in the picture and selected, but not in the diagram and not reported before it has a text. */
  @Test
  void pendingNote() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    NoteArea area = editing.newNote(300, 120);

    assertTrue(editing.hasPendingNote());
    assertSame(area.note, editing.selectedNote());
    assertEquals(300, area.frame.x);
    assertEquals(120, area.frame.y);
    assertEquals(0, host.reportedCount());
    assertEquals(THREE_LIFELINES, editing.source());
  }

  /** With its text the note is one operation which can be undone. The text decides about its width then. */
  @Test
  void completedNote() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.newNote(300, 120);

    editing.completeNote("check\nthe balance");

    SequenceNoteModel_V001 note = parsed(editing).notes().get(0);
    assertEquals("check\nthe balance", note.text);
    assertEquals(300, note.position.x);
    assertEquals(120, note.position.y);
    assertNull(note.width);
    assertNull(note.change);
    assertTrue(note.id != null);
    assertFalse(editing.hasPendingNote());
    assertEquals(1, host.reportedCount());

    editing.undo();

    assertEquals(THREE_LIFELINES, editing.source());
  }

  /** An empty text is no note: it is gone, and the history has no entry. */
  @Test
  void emptyTextDropsNote() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.newNote(300, 120);

    editing.completeNote("  ");

    assertFalse(editing.hasPendingNote());
    assertFalse(editing.hasSelection());
    assertEquals(0, host.reportedCount());
    assertEquals(THREE_LIFELINES, editing.source());
    assertTrue(editing.selectionMarks().frames.isEmpty());
  }

  /** Esc drops the note as well, and a second new note replaces a note which is still waiting for its text. */
  @Test
  void cancelledAndReplacedNote() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.newNote(300, 120);

    editing.cancelPendingNote();

    assertFalse(editing.hasPendingNote());

    editing.newNote(10, 10);
    editing.newNote(20, 20);
    editing.completeNote("second");

    assertEquals(1, parsed(editing).notes().size());
    assertEquals(20, parsed(editing).notes().get(0).position.x);
  }

  /** A note dropped left of the diagram is put at its left side, one dropped above the heads stays there: a note may
   * stand over the lifelines. */
  @Test
  void stopsAtTheLeftButMayStandAbove() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    editing.newNote(-40, -85);
    editing.completeNote("x");

    assertEquals(0, parsed(editing).notes().get(0).position.x);
    assertEquals(-85, parsed(editing).notes().get(0).position.y);
  }

  /** While changes are tracked the new note is marked as added by the change set. */
  @Test
  void addedInChangeMode() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = editing();

    editing.newNote(300, 120);
    editing.completeNote("tracked");

    SequenceNoteModel_V001 note = parsed(editing).notes().get(0);
    assertEquals(ChangeType_V001.ADDED, note.change.type);
    assertEquals("yellow", note.change.changeSet);
  }
}
