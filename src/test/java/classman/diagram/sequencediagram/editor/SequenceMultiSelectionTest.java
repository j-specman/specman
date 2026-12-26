package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.NoteArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Several elements of any kind can be selected together, with Ctrl and with a rectangle, and deleted together. */
class SequenceMultiSelectionTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n"
    + "  message (aaaaaaa1) y=120 11111111 -> 22222222 \"one\"\n"
    + "  message (aaaaaaa2) y=220 11111111 -> 22222222 \"two\"\n"
    + "  note (ccccccc1) at(600, 150) width=100 \"first\"\n"
    + "  note (ccccccc2) at(0, 250) width=100 \"second\"\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private final SequenceDiagramEditing editing = newEditing();

  private SequenceDiagramEditing newEditing() {
    try {
      return new SequenceDiagramEditing(SOURCE, host);
    }
    catch (SequenceDiagramParseException cannotHappen) {
      throw new IllegalStateException(cannotHappen);
    }
  }

  private SequenceDiagramLayout layout() throws SequenceDiagramParseException {
    return host.renderer().laidOut(new SequenceDiagramParser_V001().parse(editing.source()));
  }

  private Point2D onNote(String id) throws SequenceDiagramParseException {
    NoteArea area = layout().noteAreas.stream().filter(candidate -> id.equals(candidate.note.id)).findFirst()
      .orElseThrow();
    return new Point2D.Double(area.frame.getCenterX(), area.frame.getCenterY());
  }

  private Point2D onMessage(String id) throws SequenceDiagramParseException {
    MessageArea area = layout().messageAreas.stream().filter(candidate -> id.equals(candidate.message.id)).findFirst()
      .orElseThrow();
    return new Point2D.Double(area.fromX + 0.2 * (area.toX - area.fromX), area.arrowY);
  }

  private Point2D onLifelineHead() throws SequenceDiagramParseException {
    LifelineArea area = layout().lifelineAreas.get(1);
    return new Point2D.Double(area.head.getCenterX(), area.head.getCenterY());
  }

  private List<String> selectedIds() {
    return editing.selectedElements().stream().map((AbstractElementModel_V001 element) -> element.id).toList();
  }

  private void pullBand(Point2D from, Point2D to, boolean isAdditive) {
    if (isAdditive) {
      editing.pressWithCtrl(from, TOLERANCE);
    }
    else {
      editing.selectAt(from, TOLERANCE);
      editing.startRubberBand(from);
    }
    editing.dragTo(to);
    editing.endDrag();
  }

  /** Ctrl adds an element of another kind to the selected one, and takes it out again. */
  @Test
  void ctrlClickAddsAndRemoves() throws SequenceDiagramParseException {
    editing.selectAt(onNote("ccccccc1"), TOLERANCE);

    editing.pressWithCtrl(onLifelineHead(), TOLERANCE);
    assertEquals(List.of("ccccccc1", "22222222"), selectedIds());
    assertTrue(editing.hasSelection());
    assertEquals(null, editing.selectedNote());

    editing.pressWithCtrl(onNote("ccccccc1"), TOLERANCE);
    assertEquals(List.of("22222222"), selectedIds());
    assertEquals("22222222", editing.selectedLifeline().id);
  }

  /** A press without Ctrl makes the element below it the only selected one. */
  @Test
  void plainClickCollapsesTheGroup() throws SequenceDiagramParseException {
    editing.selectAt(onNote("ccccccc1"), TOLERANCE);
    editing.pressWithCtrl(onMessage("aaaaaaa2"), TOLERANCE);

    editing.selectAt(onNote("ccccccc2"), TOLERANCE);

    assertEquals(List.of("ccccccc2"), selectedIds());
  }

  /** The rectangle selects what it encloses completely, not what it only touches. */
  @Test
  void rectangleSelectsWhatItEncloses() throws SequenceDiagramParseException {
    pullBand(new Point2D.Double(-10, 140), new Point2D.Double(800, 290), false);

    assertEquals(List.of("aaaaaaa2", "ccccccc1", "ccccccc2"), selectedIds().stream().sorted().toList());
    assertFalse(selectedIds().contains("aaaaaaa1"));
  }

  /** A rectangle with Ctrl keeps what was selected. */
  @Test
  void rectangleWithCtrlKeepsTheSelection() throws SequenceDiagramParseException {
    editing.selectAt(onNote("ccccccc2"), TOLERANCE);

    pullBand(new Point2D.Double(590, 140), new Point2D.Double(800, 235), true);

    assertEquals(List.of("ccccccc1", "ccccccc2"), selectedIds().stream().sorted().toList());
  }

  /** Delete takes away everything which is selected, of every kind, as one operation. */
  @Test
  void deletesMixedSelection() throws SequenceDiagramParseException {
    editing.selectAt(onNote("ccccccc1"), TOLERANCE);
    editing.pressWithCtrl(onMessage("aaaaaaa2"), TOLERANCE);
    editing.pressWithCtrl(onLifelineHead(), TOLERANCE);

    editing.deleteSelected();

    String source = editing.source();
    assertFalse(source.contains("ccccccc1"));
    assertFalse(source.contains("aaaaaaa2"));
    assertFalse(source.contains("22222222"));
    assertTrue(source.contains("ccccccc2"));
    assertEquals(1, host.reportedCount());
    assertFalse(editing.hasSelection());
  }

  /** Select all takes everything in, and deleting it leaves an empty diagram. */
  @Test
  void selectAllAndDelete() throws SequenceDiagramParseException {
    editing.selectAllElements();

    assertEquals(6, editing.selectedElements().size());
    editing.deleteSelected();

    assertFalse(editing.source().contains("lifeline"));
    assertFalse(editing.source().contains("note"));
  }

  private NoteArea note(String id) throws SequenceDiagramParseException {
    return layout().noteAreas.stream().filter(candidate -> id.equals(candidate.note.id)).findFirst().orElseThrow();
  }

  private void selectBothNotes() throws SequenceDiagramParseException {
    editing.selectAt(onNote("ccccccc1"), TOLERANCE);
    editing.pressWithCtrl(onNote("ccccccc2"), TOLERANCE);
  }

  /** Dragging one note of a group of notes moves all of them by the same distance, as one operation, and the group
   * stays selected. */
  @Test
  void groupOfNotesMovesTogether() throws SequenceDiagramParseException {
    selectBothNotes();
    NoteArea firstBefore = note("ccccccc1");
    NoteArea secondBefore = note("ccccccc2");
    Point2D press = onNote("ccccccc1");

    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX() + 30, press.getY() - 20));
    editing.endDrag();

    assertEquals(firstBefore.frame.getX() + 30, note("ccccccc1").frame.getX(), 0.5);
    assertEquals(firstBefore.frame.getY() - 20, note("ccccccc1").frame.getY(), 0.5);
    assertEquals(secondBefore.frame.getX() + 30, note("ccccccc2").frame.getX(), 0.5);
    assertEquals(secondBefore.frame.getY() - 20, note("ccccccc2").frame.getY(), 0.5);
    assertEquals(1, host.reportedCount());
    assertEquals(2, editing.selectedElements().size());
  }

  /** The group stops as a whole at the left side of the diagram, so the notes keep their distance. */
  @Test
  void groupStopsAtTheLeftSide() throws SequenceDiagramParseException {
    selectBothNotes();
    double distanceBefore = note("ccccccc1").frame.getX() - note("ccccccc2").frame.getX();
    Point2D press = onNote("ccccccc1");

    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX() - 900, press.getY()));
    editing.endDrag();

    assertEquals(0, note("ccccccc2").frame.getX(), 0.5);
    assertEquals(distanceBefore, note("ccccccc1").frame.getX() - note("ccccccc2").frame.getX(), 0.5);
  }

  /** A click on a member without moving makes it the only selected one, and changes nothing. */
  @Test
  void clickOnAMemberCollapsesTheGroup() throws SequenceDiagramParseException {
    selectBothNotes();
    Point2D press = onNote("ccccccc2");

    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.endDrag();

    assertEquals(List.of("ccccccc2"), selectedIds());
    assertEquals(0, host.reportedCount());
  }

  /** A group with something else than notes in it doesn't move, but a click on a member still collapses it. */
  @Test
  void mixedGroupDoesNotMove() throws SequenceDiagramParseException {
    editing.selectAt(onNote("ccccccc1"), TOLERANCE);
    editing.pressWithCtrl(onMessage("aaaaaaa2"), TOLERANCE);
    NoteArea before = note("ccccccc1");
    Point2D press = onNote("ccccccc1");

    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX() + 50, press.getY() + 50));
    editing.endDrag();

    assertEquals(before.frame.getX(), note("ccccccc1").frame.getX(), 0.5);
    assertEquals(0, host.reportedCount());
    assertEquals(List.of("ccccccc1"), selectedIds());
  }

  /** The arrow keys move a group of notes, and only that kind of group. */
  @Test
  void arrowKeysMoveAGroupOfNotes() throws SequenceDiagramParseException {
    selectBothNotes();
    double before = note("ccccccc2").frame.getY();

    assertTrue(editing.canNudge(0, 1));
    editing.nudgeSelected(0, 10);

    assertEquals(before + 10, note("ccccccc2").frame.getY(), 0.5);
    editing.pressWithCtrl(onMessage("aaaaaaa2"), TOLERANCE);
    assertFalse(editing.canNudge(0, 1));
  }
}
