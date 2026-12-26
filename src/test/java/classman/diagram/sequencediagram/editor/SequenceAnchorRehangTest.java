package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceAnchorRehangTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String HEAD = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) at(240)\n  lifeline C at(380)\n"
    + "  message (eeeeeee1) 11111111 -> 22222222 \"go\"\n"
    + "  note (aaaaaaa1) at(400, 250) width=100 \"placed\"\n";
  private static final String PLAIN = HEAD + "  anchor (cccccc01) aaaaaaa1 -- 22222222\n}";
  private static final String ADDED = HEAD + "  anchor (cccccc01) change(added, yellow) aaaaaaa1 -- 22222222\n}";
  private static final String TWO_LINES = HEAD + "  anchor (cccccc01) aaaaaaa1 -- 22222222\n"
    + "  anchor (cccccc02) aaaaaaa1 -- 11111111\n}";
  private static final String REMOVED_LINE = HEAD
    + "  anchor (cccccc01) change(removed, yellow) aaaaaaa1 -- 22222222\n}";
  private static final String REMOVED_LIFELINE = PLAIN.replace("lifeline C at(380)",
    "lifeline C (33333333) change(removed, yellow) at(380)")
    .replace("  note (", "  message (eeeeeee2) 22222222 -> 33333333 \"on\"\n  note (");
  private static final double TOLERANCE = 4;

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingWithSelectedLine(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, host);
    List<Point2D> points = layoutOf(source).anchorLineAreas.get(0).points();
    editing.selectAt(new Point2D.Double((points.get(0).getX() + points.get(1).getX()) / 2,
      (points.get(0).getY() + points.get(1).getY()) / 2), TOLERANCE);
    assertEquals("cccccc01", editing.selectedAnchorLine().id);
    return editing;
  }

  private SequenceDiagramLayout layoutOf(String source) throws SequenceDiagramParseException {
    return host.renderer().laidOut(new SequenceDiagramParser_V001().parse(source));
  }

  private static SequenceDiagramModel_V001 modelOf(SequenceDiagramEditing editing)
      throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private static Point2D centerOf(Rectangle2D area) {
    return new Point2D.Double(area.getCenterX(), area.getCenterY());
  }

  private Point2D headOfC() throws SequenceDiagramParseException {
    return centerOf(layoutOf(PLAIN).lifelineAreas.get(2).head);
  }

  private static void dragEnd(SequenceDiagramEditing editing, Point2D to) {
    editing.startDrag(editing.selectedHandles().get(1), TOLERANCE);
    editing.dragTo(to);
  }

  /** The end dropped on a lifeline without an ID hangs onto it, which gets an ID, in one undoable operation. */
  @Test
  void endHungOntoLifelineGivingId() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(PLAIN);

    dragEnd(editing, headOfC());
    editing.endDrag();

    SequenceDiagramModel_V001 model = modelOf(editing);
    String idOfC = model.lifelines().get(2).id;
    assertNotNull(idOfC);
    assertEquals(idOfC, model.anchorLines().get(0).targetId);
    assertNotNull(model.anchorLines().get(0).end);
    editing.undo();
    assertEquals(PLAIN, editing.source());
  }

  /** The end dropped on the arrow of a message hangs onto the message. */
  @Test
  void endHungOntoMessage() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(PLAIN);
    Rectangle2D message = layoutOf(PLAIN).messageAreas.get(0).textArea;

    dragEnd(editing, centerOf(message));
    editing.endDrag();

    assertEquals("eeeeeee1", modelOf(editing).anchorLines().get(0).targetId);
  }

  /** While the mouse is on a target which the end would hang onto, the target is framed. */
  @Test
  void targetFramedWhileDragging() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(PLAIN);

    dragEnd(editing, headOfC());

    assertEquals(1, editing.selectionMarks().frames.size());
    assertTrue(editing.selectionMarks().frames.get(0).contains(headOfC()));
    editing.cancelDrag();
    assertTrue(editing.selectionMarks().frames.isEmpty());
  }

  /** As soon as the end handle is pressed, the target the line hangs on is framed, so the user sees what to hit. */
  @Test
  void ownTargetFramedAtStart() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(PLAIN);

    editing.startDrag(editing.selectedHandles().get(1), TOLERANCE);

    assertEquals(1, editing.selectionMarks().frames.size());
    assertEquals(layoutOf(PLAIN).lifelineAreas.get(1).head, editing.selectionMarks().frames.get(0));
  }

  /** Esc puts back the target and the ID which was given: deleting the line writes the live diagram. */
  @Test
  void cancelPutsEverythingBack() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(PLAIN);

    dragEnd(editing, headOfC());
    assertTrue(editing.cancelDrag());
    editing.deleteSelected();

    assertEquals(1, host.reportedCount());
    assertNull(modelOf(editing).lifelines().get(2).id);
  }

  /** An ID given to a target stays no longer than the end does: moving on takes it away again. */
  @Test
  void movingOnTakesGivenIdBack() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(PLAIN);

    dragEnd(editing, headOfC());
    editing.dragTo(centerOf(layoutOf(PLAIN).lifelineAreas.get(1).head));
    editing.endDrag();

    SequenceDiagramModel_V001 model = modelOf(editing);
    assertNull(model.lifelines().get(2).id);
    assertEquals("22222222", model.anchorLines().get(0).targetId);
  }

  /** Where the mouse is on no target, the end keeps the target it caught last. */
  @Test
  void endKeepsLastTarget() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(PLAIN);

    dragEnd(editing, headOfC());
    editing.dragTo(new Point2D.Double(600, 120));
    editing.endDrag();

    SequenceDiagramModel_V001 model = modelOf(editing);
    assertEquals(model.lifelines().get(2).id, model.anchorLines().get(0).targetId);
  }

  /** What the note is attached to by another line is no target. */
  @Test
  void targetOfOtherLineIsNoTarget() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(TWO_LINES);

    dragEnd(editing, centerOf(layoutOf(TWO_LINES).lifelineAreas.get(0).head));
    editing.endDrag();

    assertEquals("22222222", modelOf(editing).anchorLines().get(0).targetId);
  }

  /** A line which a change set has removed is as good as gone: its end is not hung onto anything else. */
  @Test
  void removedLineStaysOnItsTarget() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(REMOVED_LINE);

    dragEnd(editing, headOfC());
    editing.endDrag();

    assertEquals("22222222", modelOf(editing).anchorLines().get(0).targetId);
  }

  /** A lifeline which a change set has removed is no target. */
  @Test
  void removedLifelineIsNoTarget() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(REMOVED_LIFELINE);

    dragEnd(editing, centerOf(layoutOf(REMOVED_LIFELINE).lifelineAreas.get(2).head));
    editing.endDrag();

    assertEquals("22222222", modelOf(editing).anchorLines().get(0).targetId);
  }

  /** A message which hangs on a removed lifeline is no target, though no change set has marked it itself. */
  @Test
  void messageOfRemovedLifelineIsNoTarget() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(REMOVED_LIFELINE);

    dragEnd(editing, centerOf(layoutOf(REMOVED_LIFELINE).messageAreas.get(1).textArea));
    editing.endDrag();

    assertEquals("22222222", modelOf(editing).anchorLines().get(0).targetId);
  }

  /** While changes are tracked, a line which no change set has added only slides along its own target. */
  @Test
  void trackedLineStaysOnItsTarget() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(PLAIN);
    host.trackedChangeSet = "yellow";

    dragEnd(editing, headOfC());
    editing.endDrag();

    AnchorLineModel_V001 line = modelOf(editing).anchorLines().get(0);
    assertEquals("22222222", line.targetId);
    assertNull(modelOf(editing).lifelines().get(2).id);
  }

  /** While changes are tracked, a line which a change set added may be hung onto another target. */
  @Test
  void trackedAddedLineMayHang() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingWithSelectedLine(ADDED);
    host.trackedChangeSet = "yellow";

    dragEnd(editing, headOfC());
    editing.endDrag();

    SequenceDiagramModel_V001 model = modelOf(editing);
    assertEquals(model.lifelines().get(2).id, model.anchorLines().get(0).targetId);
    assertFalse(model.anchorLines().get(0).targetId.equals("22222222"));
  }
}
