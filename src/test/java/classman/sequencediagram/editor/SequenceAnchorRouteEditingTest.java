package classman.sequencediagram.editor;

import classman.common.model.v001.AnchorLineModel_V001;
import classman.common.model.v001.Side_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.sequencediagram.render.LifelineArea;
import classman.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceAnchorRouteEditingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) at(240)\n  message (eeeeeee1) 11111111 -> 22222222 \"go\"\n"
    + "  note (aaaaaaa1) at(400, 200) width=100 \"placed\"\n"
    + "  anchor (cccccc01) aaaaaaa1 -- 22222222 route (300, 150)\n}";
  private static final double TOLERANCE = 4;

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private SequenceDiagramEditing editing() throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(SOURCE, host);
  }

  private SequenceDiagramLayout layoutOf(String source) throws SequenceDiagramParseException {
    return host.renderer().laidOut(new SequenceDiagramParser_V001().parse(source));
  }

  private static AnchorLineModel_V001 lineOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source()).anchorLines().get(0);
  }

  /** @return the editing with the line selected, by a press on the middle of its first part */
  private SequenceDiagramEditing withSelectedLine() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    List<Point2D> points = layoutOf(SOURCE).anchorLineAreas.get(0).points();
    editing.selectAt(new Point2D.Double((points.get(0).getX() + points.get(1).getX()) / 2,
      (points.get(0).getY() + points.get(1).getY()) / 2), TOLERANCE);
    assertEquals("cccccc01", editing.selectedAnchorLine().id);
    return editing;
  }

  private static void drag(SequenceDiagramEditing editing, Point2D from, Point2D to) {
    editing.startDrag(from, TOLERANCE);
    editing.dragTo(to);
  }

  /** The selected line shows a handle at its start, at each waypoint and at its end. */
  @Test
  void handlesOfSelectedLine() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = withSelectedLine();

    assertEquals(3, editing.selectionMarks().handles.size());
    assertEquals(new Point2D.Double(300, 150), editing.selectionMarks().handles.get(1));
  }

  /** A press on a handle keeps the line selected, also where a lifeline is below the handle. */
  @Test
  void pressOnHandleKeepsSelection() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = withSelectedLine();
    Point2D end = editing.selectedHandles().get(2);

    editing.selectAt(end, TOLERANCE);

    assertEquals("cccccc01", editing.selectedAnchorLine().id);
    assertNull(editing.selectedLifeline());
  }

  /** A waypoint follows the mouse, and the move is one operation which can be undone. */
  @Test
  void waypointDragged() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = withSelectedLine();

    drag(editing, new Point2D.Double(300, 150), new Point2D.Double(310, 170));
    editing.endDrag();

    assertEquals(310, lineOf(editing).waypoints.get(0).x);
    assertEquals(170, lineOf(editing).waypoints.get(0).y);
    assertEquals(1, host.reportedCount());

    editing.undo();

    assertEquals(SOURCE, editing.source());
  }

  /** Esc puts the waypoint back, and nothing is reported. */
  @Test
  void dragCancelled() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = withSelectedLine();
    drag(editing, new Point2D.Double(300, 150), new Point2D.Double(310, 170));

    assertTrue(editing.cancelDrag());

    assertEquals(300, new SequenceDiagramParser_V001().parse(editing.source()).anchorLines().get(0).waypoints.get(0).x);
    assertEquals(new Point2D.Double(300, 150), editing.selectedHandles().get(1));
    assertEquals(0, host.reportedCount());
  }

  /** The end slides along the border of the head of its lifeline and is fixed there. */
  @Test
  void endSlidesAlongHead() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = withSelectedLine();
    LifelineArea head = layoutOf(SOURCE).lifelineAreas.get(1);

    drag(editing, editing.selectedHandles().get(2), new Point2D.Double(head.head.getX() + 20, head.head.getMaxY() + 0.5));
    editing.endDrag();

    AnchorLineModel_V001 line = lineOf(editing);
    assertEquals(Side_V001.BOTTOM, line.end.side);
    assertEquals(20, line.end.offset);
    assertEquals(1, host.reportedCount());
  }

  /** The end slides along the dashed line of its lifeline and is fixed there in percent. */
  @Test
  void endSlidesAlongLifelineLine() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = withSelectedLine();
    LifelineArea lifeline = layoutOf(SOURCE).lifelineAreas.get(1);
    double middle = (lifeline.head.getMaxY() + lifeline.lineBottom) / 2;

    drag(editing, editing.selectedHandles().get(2), new Point2D.Double(lifeline.centerX() + 1, middle));
    editing.endDrag();

    AnchorLineModel_V001 line = lineOf(editing);
    assertTrue(line.end.isOnLine());
    assertEquals(50, line.end.offset, 1);
  }

  /** The start slides along the border of the note and is fixed there. */
  @Test
  void startSlidesAlongNote() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = withSelectedLine();

    drag(editing, editing.selectedHandles().get(0), new Point2D.Double(450, 199.5));
    editing.endDrag();

    AnchorLineModel_V001 line = lineOf(editing);
    assertEquals(Side_V001.TOP, line.start.side);
    assertEquals(50, line.start.offset);
  }

  /** A press on the line, away from its handles, drags nothing. */
  @Test
  void noHandleNoDrag() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = withSelectedLine();
    List<Point2D> points = editing.selectedHandles();
    Point2D onLine = new Point2D.Double((points.get(0).getX() + points.get(1).getX()) / 2,
      (points.get(0).getY() + points.get(1).getY()) / 2);

    drag(editing, onLine, new Point2D.Double(onLine.getX() + 30, onLine.getY() + 30));
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertFalse(editing.cancelDrag());
  }
}
