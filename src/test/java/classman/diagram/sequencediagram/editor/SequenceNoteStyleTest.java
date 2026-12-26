package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceNoteStyleTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n"
    + "  note (aaaaaaa1) at(100, 100) width=100 \"plain\"\n"
    + "  note (aaaaaaa2) change(removed, yellow) at(300, 100) width=100 \"removed\"\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private static ElementStyleModel_V001 style(String fill) {
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = fill;
    return style;
  }

  private static SequenceNoteModel_V001 note(SequenceDiagramEditing editing, String id)
      throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source()).notes().stream()
      .filter(note -> id.equals(note.id)).findFirst().orElseThrow();
  }

  private SequenceDiagramEditing editing() throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(SOURCE, host);
  }

  /** @return the note of the editing itself (not of a copy read from its source), found by selecting it */
  private static SequenceNoteModel_V001 noteAt(SequenceDiagramEditing editing, double x) {
    editing.selectAt(new Point2D.Double(x, 110), 4);
    return editing.selectedNote();
  }

  private static SequenceNoteModel_V001 plain(SequenceDiagramEditing editing) {
    return noteAt(editing, 110);
  }

  private static SequenceNoteModel_V001 removed(SequenceDiagramEditing editing) {
    return noteAt(editing, 310);
  }

  /** A style is one operation which can be undone, and marks nothing, also while changes are tracked. */
  @Test
  void styleSetAsOneOperation() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = editing();

    editing.setStyle(plain(editing), style("#ffee00"));

    assertEquals("#ffee00", note(editing, "aaaaaaa1").style.fill);
    assertNull(note(editing, "aaaaaaa1").change);
    assertEquals(1, host.reportedCount());

    editing.undo();

    assertEquals(SOURCE, editing.source());
  }

  /** A style which the note has already is no operation, and a style without parts gives the standard look back. */
  @Test
  void sameStyleIsNoOperation() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.setStyle(plain(editing), style("#ffee00"));

    editing.setStyle(plain(editing), style("#ffee00"));
    assertEquals(1, host.reportedCount());

    editing.setStyle(plain(editing), new ElementStyleModel_V001());
    assertEquals(2, host.reportedCount());
    assertFalse(editing.source().contains("style("), editing.source());
  }

  /** The note keeps a copy of the style, so changing the one which was given doesn't change the note. */
  @Test
  void noteKeepsACopy() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    ElementStyleModel_V001 given = style("#ffee00");
    editing.setStyle(plain(editing), given);

    given.fill = "#000000";

    assertEquals("#ffee00", note(editing, "aaaaaaa1").style.fill);
  }

  /** A note which a change set has removed can't get a style, and says why. */
  @Test
  void removedNoteHasNoStyle() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    SequenceNoteModel_V001 removed = removed(editing);

    assertTrue(editing.canChangeStyle(plain(editing)).can());
    assertFalse(editing.canChangeStyle(removed).can());
    assertFalse(editing.canChangeStyle(removed).whyNot().isEmpty());
    editing.setStyle(removed(editing), style("#ffee00"));
    assertEquals(0, host.reportedCount());
  }
}
