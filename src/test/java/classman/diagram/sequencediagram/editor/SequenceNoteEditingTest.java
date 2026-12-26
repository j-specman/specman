package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.NoteArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static classman.diagram.sequencediagram.editor.SequenceSelectingTest.THREE_LIFELINES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceNoteEditingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String WITH_NOTES = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) at(240)\n  message 11111111 -> 22222222 \"go\"\n"
    + "  note (aaaaaaa1) at(400, 200) width=100 \"placed\"\n"
    + "  note (aaaaaaa2) width=100 \"first stacked\"\n"
    + "  note (aaaaaaa3) width=100 \"second stacked\"\n}";
  private static final Point2D IN_PLACED = new Point2D.Double(450, 210);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(WITH_NOTES);

  private SequenceDiagramEditing editing() throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(WITH_NOTES, host);
  }

  private static SequenceDiagramModel_V001 parsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private static SequenceNoteModel_V001 note(SequenceDiagramModel_V001 diagram, String id) {
    return diagram.notes().stream().filter(note -> id.equals(note.id)).findFirst().orElseThrow();
  }

  private SequenceDiagramEditing dragged(Point2D from, Point2D to) throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.selectAt(from, 4);
    editing.startDrag(from, 4);
    editing.dragTo(to);
    return editing;
  }

  /** A press on a note selects it, and the canvas gets a frame around its box. */
  @Test
  void clickSelectsNote() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    editing.selectAt(IN_PLACED, 4);

    assertEquals("aaaaaaa1", editing.selectedNote().id);
    assertNull(editing.selectedLifeline());
    assertTrue(editing.selectionMarks().frames.get(0).contains(IN_PLACED));
    assertTrue(editing.hasSelection());
  }

  /** A note is drawn on top, so it wins over the lifeline head below it. */
  @Test
  void noteWinsOverLifeline() throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  lifeline A (11111111) at(100)\n  note (aaaaaaa1) at(60, 0) width=100 \"x\"\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, new RecordingSequenceEditorHost(source));

    editing.selectAt(new Point2D.Double(100, 5), 4);

    assertEquals("aaaaaaa1", editing.selectedNote().id);
    assertNull(editing.selectedLifeline());
  }

  /** The note follows the mouse, and the move is one operation which can be undone. */
  @Test
  void notePlacedByDrag() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = dragged(IN_PLACED, new Point2D.Double(480, 230));

    editing.endDrag();

    SequenceNoteModel_V001 moved = note(parsed(editing), "aaaaaaa1");
    assertEquals(430, moved.position.x);
    assertEquals(220, moved.position.y);
    assertEquals(1, host.reportedCount());

    editing.undo();

    assertEquals(WITH_NOTES, editing.source());
  }

  /** A press and release without a move changes nothing and reports nothing. */
  @Test
  void clickMovesNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.selectAt(IN_PLACED, 4);
    editing.startDrag(IN_PLACED, 4);

    editing.endDrag();

    assertEquals(0, host.reportedCount());
  }

  /** A note which is dragged left of the diagram stops at its left side, and one which is dragged above the top goes on:
   * it may stand over the heads of the lifelines. */
  @Test
  void stopsAtTheLeftButMayGoAbove() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = dragged(IN_PLACED, new Point2D.Double(-500, -500));

    editing.endDrag();

    SequenceNoteModel_V001 moved = note(parsed(editing), "aaaaaaa1");
    assertEquals(0, moved.position.x);
    assertTrue(moved.position.y < 0, "y: " + moved.position.y);
  }

  /** The notes without a position keep their places when one of them is moved: the others get a position. */
  @Test
  void otherStackedNotesStay() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    SequenceDiagramModel_V001 before = parsed(editing);
    SequenceDiagramLayout layout = host.renderer().laidOut(before);
    NoteArea first = layout.areaOf(note(before, "aaaaaaa2"));
    NoteArea second = layout.areaOf(note(before, "aaaaaaa3"));
    Point2D inFirst = new Point2D.Double(first.frame.x + 10, first.frame.y + 5);
    editing.selectAt(inFirst, 4);
    editing.startDrag(inFirst, 4);

    editing.dragTo(new Point2D.Double(inFirst.getX() + 100, inFirst.getY() + 300));
    editing.endDrag();

    SequenceDiagramModel_V001 diagram = parsed(editing);
    assertEquals(Math.round(first.frame.x) + 100, note(diagram, "aaaaaaa2").position.x);
    assertEquals(Math.round(first.frame.y) + 300, note(diagram, "aaaaaaa2").position.y);
    assertEquals(Math.round(second.frame.x), note(diagram, "aaaaaaa3").position.x);
    assertEquals(Math.round(second.frame.y), note(diagram, "aaaaaaa3").position.y);
    assertEquals(400, note(diagram, "aaaaaaa1").position.x);
  }

  /** Cancelling the drag puts the note back and reports nothing. */
  @Test
  void cancelledDrag() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = dragged(IN_PLACED, new Point2D.Double(480, 230));

    assertTrue(editing.cancelDrag());
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertEquals(WITH_NOTES, editing.source());
  }

  /** Deleting the selected note takes it out, as one operation which can be undone. */
  @Test
  void noteDeleted() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.selectAt(IN_PLACED, 4);

    editing.deleteSelected();

    assertEquals(2, parsed(editing).notes().size());
    assertFalse(editing.hasSelection());
    assertEquals(1, host.reportedCount());

    editing.undo();

    assertEquals(WITH_NOTES, editing.source());
  }

  /** While changes are tracked a note is marked as removed, and gets the ID which the mark needs. */
  @Test
  void noteMarkedInChangeMode() throws SequenceDiagramParseException {
    String source = THREE_LIFELINES.replace("\n}", "\n  note at(400, 200) width=100 \"no id\"\n}");
    RecordingSequenceEditorHost tracking = new RecordingSequenceEditorHost(source);
    tracking.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, tracking);
    editing.selectAt(IN_PLACED, 4);

    editing.deleteSelected();

    SequenceNoteModel_V001 marked = parsed(editing).notes().get(0);
    assertTrue(marked.isRemoved());
    assertEquals("yellow", marked.change.changeSet);
    assertTrue(marked.id != null);
  }
}
