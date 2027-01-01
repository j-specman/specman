package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A link is selected together with other elements: by Ctrl+click, by a rectangle, by select all. A group of notes and
 * links moves and is deleted together. */
class SeqLinkGroupTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String LINKS = "link (c1c1c1c1) at(400, 300) <<classdiagram>> \"classman://#bbbbbbbb,Kunden\"\n"
    + "  link (c2c2c2c2) at(600, 340) <<sketchdiagram>> \"classman://#cccccccc,Maske\"";
  private static final String BASE = "lifeline A (11111111) at(100)\n  lifeline B (22222222)\n"
    + "  message 11111111 -> 22222222 \"go\"";
  private static final String NOTE = "note (a1a1a1a1) at(420, 120) width=100 \"placed\"";
  private static final String SOURCE = "sequencediagram {\n  " + BASE + "\n  " + NOTE + "\n  " + LINKS + "\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private static Point2D centerOfLink(SequenceDiagramEditing editing, int index) {
    Rectangle2D frame = editing.layout().linkAreas.get(index).frame;
    return new Point2D.Double(frame.getCenterX(), frame.getCenterY());
  }

  private static Point2D centerOfNote(SequenceDiagramEditing editing) {
    Rectangle2D frame = editing.layout().noteAreas.get(0).frame;
    return new Point2D.Double(frame.getCenterX(), frame.getCenterY());
  }

  private static SequenceDiagramModel_V001 parsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private SequenceDiagramEditing open(String source) throws SequenceDiagramParseException {
    host.history.set(0, source);
    return new SequenceDiagramEditing(source, host);
  }

  private static void drag(SequenceDiagramEditing editing, Point2D press, double dx, double dy) {
    editing.selectAt(press, TOLERANCE);
    editing.startDrag(press, TOLERANCE);
    editing.dragTo(new Point2D.Double(press.getX() + dx, press.getY() + dy));
    editing.endDrag();
  }

  /** Ctrl+click adds the link to a selected note, and takes it out again. */
  @Test
  void ctrlClickAddsAndRemovesLink() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOfNote(editing), TOLERANCE);

    editing.pressWithCtrl(centerOfLink(editing, 0), TOLERANCE);

    assertEquals(2, editing.selectedElements().size());

    editing.pressWithCtrl(centerOfLink(editing, 0), TOLERANCE);

    assertEquals(1, editing.selectedElements().size());
    assertNull(editing.selectedLink());
  }

  /** Select all takes the links with the rest. */
  @Test
  void selectAllTakesLinks() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);

    editing.selectAllElements();

    long links = editing.selectedElements().stream().filter(LinkModel_V001.class::isInstance).count();
    assertEquals(2, links);
  }

  /** A rectangle around the links selects them. */
  @Test
  void rubberBandTakesLinks() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);

    editing.startRubberBand(new Point2D.Double(380, 280));
    editing.dragTo(new Point2D.Double(900, 500));
    editing.endDrag();

    assertEquals(2, editing.selectedElements().size());
    assertTrue(editing.selectedElements().stream().allMatch(LinkModel_V001.class::isInstance));
  }

  /** Two links together move by the same distance, as one operation, and nothing else changes. */
  @Test
  void groupOfLinksMoves() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOfLink(editing, 0), TOLERANCE);
    editing.pressWithCtrl(centerOfLink(editing, 1), TOLERANCE);

    drag(editing, centerOfLink(editing, 0), 30, 20);

    List<LinkModel_V001> links = parsed(editing).links();
    assertEquals(430, links.get(0).x);
    assertEquals(320, links.get(0).y);
    assertEquals(630, links.get(1).x);
    assertEquals(360, links.get(1).y);
    assertEquals(1, host.reportedCount());
  }

  /** The group stops as a whole at the top left corner of the diagram, so the links keep their distances. */
  @Test
  void groupOfLinksStopsAsAWhole() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOfLink(editing, 0), TOLERANCE);
    editing.pressWithCtrl(centerOfLink(editing, 1), TOLERANCE);

    drag(editing, centerOfLink(editing, 0), -2000, -2000);

    List<LinkModel_V001> links = parsed(editing).links();
    assertEquals(0, links.get(0).x);
    assertEquals(0, links.get(0).y);
    assertEquals(200, links.get(1).x);
    assertEquals(40, links.get(1).y);
  }

  /** Moving links only leaves the places of the notes as they are, with no position written for a note which has none. */
  @Test
  void movingLinksDoesNotFixNotes() throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  " + BASE + "\n  note \"floating\"\n  " + LINKS + "\n}";
    SequenceDiagramEditing editing = open(source);
    editing.selectAt(centerOfLink(editing, 0), TOLERANCE);
    editing.pressWithCtrl(centerOfLink(editing, 1), TOLERANCE);

    drag(editing, centerOfLink(editing, 0), 30, 20);

    assertNull(parsed(editing).notes().get(0).position);
  }

  /** A note and a link together move by the same distance. */
  @Test
  void noteAndLinkMoveTogether() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOfNote(editing), TOLERANCE);
    editing.pressWithCtrl(centerOfLink(editing, 0), TOLERANCE);
    Rectangle2D noteBefore = editing.layout().noteAreas.get(0).frame;

    drag(editing, centerOfNote(editing), 25, 35);

    SequenceDiagramModel_V001 model = parsed(editing);
    SequenceNoteModel_V001 note = model.notes().get(0);
    assertEquals(noteBefore.getX() + 25, note.position.x, 0.5);
    assertEquals(noteBefore.getY() + 35, note.position.y, 0.5);
    assertEquals(425, model.links().get(0).x);
    assertEquals(335, model.links().get(0).y);
    assertEquals(600, model.links().get(1).x);
    assertEquals(1, host.reportedCount());
  }

  /** A group with something else than notes and links in it, like everything at once, doesn't move. */
  @Test
  void everythingAtOnceDoesNotMove() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);

    editing.selectAllElements();

    assertFalse(editing.canNudge(0, 1));
  }

  /** The arrow keys move a group of links. */
  @Test
  void arrowKeysMoveAGroupOfLinks() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOfLink(editing, 0), TOLERANCE);
    editing.pressWithCtrl(centerOfLink(editing, 1), TOLERANCE);

    assertTrue(editing.canNudge(10, 0));
    editing.nudgeSelected(10, -5);

    assertEquals(410, parsed(editing).links().get(0).x);
    assertEquals(295, parsed(editing).links().get(0).y);
    assertEquals(610, parsed(editing).links().get(1).x);
  }

  /** Delete takes the whole group, with the links marked as removed while changes are tracked. */
  @Test
  void deleteTakesTheGroup() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOfLink(editing, 0), TOLERANCE);
    editing.pressWithCtrl(centerOfLink(editing, 1), TOLERANCE);

    editing.deleteSelected();

    assertEquals(0, parsed(editing).links().size());
    assertEquals(1, parsed(editing).notes().size());
    assertEquals(1, host.reportedCount());
  }

  /** The same while changes are tracked: the links are marked, not gone. */
  @Test
  void trackedDeleteMarksTheLinks() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAllElements();

    editing.deleteSelected();

    assertEquals(ChangeType_V001.REMOVED, parsed(editing).links().get(0).change.type);
    assertEquals(ChangeType_V001.REMOVED, parsed(editing).links().get(1).change.type);
  }

  /** The marks of a group have a frame for each of its links. */
  @Test
  void groupMarksHaveFramesOfLinks() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = open(SOURCE);
    editing.selectAt(centerOfLink(editing, 0), TOLERANCE);
    editing.pressWithCtrl(centerOfLink(editing, 1), TOLERANCE);

    assertEquals(List.of(editing.layout().linkAreas.get(0).frame, editing.layout().linkAreas.get(1).frame),
      editing.selectionMarks().frames);
  }
}
