package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The anchor tool starts at a link as it does at a note, and the line from a link has no handle at its start. */
class SeqLinkAnchorTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String LINK = "link (c1c1c1c1) at(500, 200) <<classdiagram>> \"classman://#bbbbbbbb,Kunden\"";
  private static final String LIFELINES = "lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
    + "  lifeline C (33333333) at(380)\n  message 11111111 -> 22222222 \"go\"";
  private static final String PLAIN = "sequencediagram {\n  " + LIFELINES + "\n  " + LINK + "\n}";
  private static final String WITH_LINE = "sequencediagram {\n  " + LIFELINES + "\n  " + LINK
    + "\n  anchor (a1a1a1a1) c1c1c1c1 -- 22222222 route (450, 100)\n}";
  private static final Point2D ON_B = new Point2D.Double(240, 5);
  private static final Point2D ON_C = new Point2D.Double(380, 5);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(PLAIN);

  private static Point2D centerOf(SequenceDiagramEditing editing) {
    Rectangle2D frame = editing.layout().linkAreas.get(0).frame;
    return new Point2D.Double(frame.getCenterX(), frame.getCenterY());
  }

  private static SequenceDiagramModel_V001 parsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  /** A line drawn from a link to a lifeline is added as one operation, starts at the link, and the tool goes away. */
  @Test
  void drawnFromLinkToLifeline() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(PLAIN, host);

    editing.toggleAnchorTool();
    editing.startDrawing(centerOf(editing), TOLERANCE);
    editing.dragTo(ON_B);
    editing.endDrag();

    AnchorLineModel_V001 line = parsed(editing).anchorLines().get(0);
    assertEquals("c1c1c1c1", line.startId);
    assertEquals("22222222", line.targetId);
    assertNotNull(line.id);
    assertNull(line.change);
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isToolArmed());
  }

  /** While the line is drawn, it starts at the middle of the link and a frame marks what it would end at. */
  @Test
  void marksWhileDrawing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(PLAIN, host);
    Rectangle2D frame = editing.layout().linkAreas.get(0).frame;

    editing.toggleAnchorTool();
    editing.startDrawing(centerOf(editing), TOLERANCE);
    editing.dragTo(ON_B);

    assertEquals(1, editing.selectionMarks().frames.size());
    assertEquals(frame.getCenterX(), editing.selectionMarks().connectionLine.getX1(), 0.001);
    assertEquals(frame.getCenterY(), editing.selectionMarks().connectionLine.getY1(), 0.001);
  }

  /** A lifeline which the link is attached to already is no target, but another one is. */
  @Test
  void attachedTargetIsNoTargetAgain() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(WITH_LINE, host);

    editing.toggleAnchorTool();
    editing.startDrawing(centerOf(editing), TOLERANCE);
    editing.dragTo(ON_B);
    assertTrue(editing.selectionMarks().frames.isEmpty());
    editing.dragTo(ON_C);

    assertEquals(1, editing.selectionMarks().frames.size());
  }

  /** While changes are tracked the new line is marked as added. */
  @Test
  void trackedLineIsAdded() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(PLAIN, host);

    editing.toggleAnchorTool();
    editing.startDrawing(centerOf(editing), TOLERANCE);
    editing.dragTo(ON_C);
    editing.endDrag();

    assertNotNull(parsed(editing).anchorLines().get(0).change);
  }

  private SequenceDiagramEditing selectedLine() throws SequenceDiagramParseException {
    host.history.set(0, WITH_LINE);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(WITH_LINE, host);
    List<Point2D> points = editing.layout().anchorLineAreas.get(0).points();
    editing.selectAt(new Point2D.Double((points.get(1).getX() + points.get(2).getX()) / 2,
      (points.get(1).getY() + points.get(2).getY()) / 2), TOLERANCE);
    return editing;
  }

  /** The start of the line is no handle, the waypoint and the end are. */
  @Test
  void noHandleAtTheStart() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = selectedLine();
    List<Point2D> points = editing.selectedHandles();

    assertEquals(-1, editing.handleIndexAt(points.get(0), TOLERANCE));
    assertEquals(1, editing.handleIndexAt(points.get(1), TOLERANCE));
    assertEquals(2, editing.handleIndexAt(points.get(2), TOLERANCE));
  }

  /** The handles which are drawn are those which can be dragged: not the start. */
  @Test
  void startIsNotDrawnAsHandle() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = selectedLine();

    assertEquals(2, editing.selectionMarks().handles.size());
  }

  /** The end of the line can be hung onto another lifeline, as for a line from a note. */
  @Test
  void endCanBeRehung() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = selectedLine();
    Point2D end = editing.selectedHandles().get(2);

    editing.startDrag(end, TOLERANCE);
    editing.dragTo(ON_C);
    editing.endDrag();

    assertEquals("33333333", parsed(editing).anchorLines().get(0).targetId);
    assertEquals("c1c1c1c1", parsed(editing).anchorLines().get(0).startId);
  }

  /** A press on the start of the line drags nothing of the line. */
  @Test
  void pressOnTheStartKeepsTheLine() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = selectedLine();
    String before = editing.source();
    Point2D start = editing.selectedHandles().get(0);

    editing.startDrag(start, TOLERANCE);
    editing.dragTo(new Point2D.Double(start.getX() + 20, start.getY() + 20));
    editing.endDrag();

    assertEquals(before, editing.source());
  }
}
