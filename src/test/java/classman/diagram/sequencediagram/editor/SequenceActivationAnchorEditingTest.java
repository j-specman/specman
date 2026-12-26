package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.model.v001.Side_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A note can be attached to an activation: drawn with the anchor tool, hung there, and slid along the border. */
class SequenceActivationAnchorEditingTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String HEAD = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) at(240)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"go\"\n"
    + "  return (aaaaaaa2) 22222222 -> 11111111 \"back\"\n";
  private static final String BAR = "  activation (dddddd01) 22222222 from aaaaaaa1 to aaaaaaa2\n";
  private static final String NOTE = "  note (ccccccc1) at(500, 200) width=100 \"placed\"\n";
  private static final String PLAIN = HEAD + BAR + NOTE + "}";
  private static final String WITH_LINE = HEAD + BAR + NOTE + "  anchor (cccccc01) ccccccc1 -- dddddd01\n}";
  private static final Point2D IN_NOTE = new Point2D.Double(550, 210);
  private static final double TOLERANCE = 4;
  private static final double DELTA = 1.0;

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editing(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    return new SequenceDiagramEditing(source, host);
  }

  private SequenceDiagramLayout layoutOf(String source) throws SequenceDiagramParseException {
    return host.renderer().laidOut(new SequenceDiagramParser_V001().parse(source));
  }

  private static SequenceDiagramModel_V001 modelOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private static Point2D centerOf(Rectangle2D area) {
    return new Point2D.Double(area.getCenterX(), area.getCenterY());
  }

  private void draw(SequenceDiagramEditing editing, Point2D to) {
    editing.toggleAnchorTool();
    editing.startDrawing(IN_NOTE, TOLERANCE);
    editing.dragTo(to);
    editing.endDrag();
  }

  /** Released on a bar, the anchor tool adds a line to the bar, although the lifeline behind it is there too. */
  @Test
  void drawnOntoBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(PLAIN);
    Rectangle2D bar = layoutOf(PLAIN).activationAreas.get(0).bar;

    draw(editing, centerOf(bar));

    AnchorLineModel_V001 line = modelOf(editing).anchorLines().get(0);
    assertEquals("ccccccc1", line.startId);
    assertEquals("dddddd01", line.targetId);
    assertEquals(1, host.reportedCount());
  }

  /** A bar without an ID gets one when the line is drawn to it. */
  @Test
  void barWithoutIdGetsOne() throws SequenceDiagramParseException {
    String source = PLAIN.replace("activation (dddddd01)", "activation");
    SequenceDiagramEditing editing = editing(source);
    Rectangle2D bar = layoutOf(source).activationAreas.get(0).bar;

    draw(editing, centerOf(bar));

    SequenceDiagramModel_V001 model = modelOf(editing);
    assertNotNull(model.activations().get(0).id);
    assertEquals(model.activations().get(0).id, model.anchorLines().get(0).targetId);
  }

  /** While the line is drawn, the bar under the mouse is framed. */
  @Test
  void barFramedWhileDrawing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(PLAIN);
    Rectangle2D bar = layoutOf(PLAIN).activationAreas.get(0).bar;

    editing.toggleAnchorTool();
    editing.startDrawing(IN_NOTE, TOLERANCE);
    editing.dragTo(centerOf(bar));

    assertEquals(List.of(bar), editing.selectionMarks().frames);
    editing.cancelDrag();
  }

  /** A bar which a change set has removed is no target. */
  @Test
  void removedBarIsNoTarget() throws SequenceDiagramParseException {
    String source = PLAIN.replace("activation (dddddd01)", "activation (dddddd01) change(removed, yellow)");
    SequenceDiagramEditing editing = editing(source);
    Rectangle2D bar = layoutOf(source).activationAreas.get(0).bar;

    draw(editing, centerOf(bar));

    assertTrue(modelOf(editing).anchorLines().isEmpty());
  }

  /** The end handle slides along the border of the bar and fixes the end there, in percent of the side. */
  @Test
  void endSlidesAlongBorderInPercent() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(WITH_LINE);
    ActivationArea area = layoutOf(WITH_LINE).activationAreas.get(0);
    List<Point2D> points = layoutOf(WITH_LINE).anchorLineAreas.get(0).points();
    editing.selectAt(new Point2D.Double((points.get(0).getX() + points.get(1).getX()) / 2,
      (points.get(0).getY() + points.get(1).getY()) / 2), TOLERANCE);
    assertEquals("cccccc01", editing.selectedAnchorLine().id);

    editing.startDrag(editing.selectedHandles().get(1), TOLERANCE);
    editing.dragTo(new Point2D.Double(area.bar.getMaxX(), area.bar.getY() + area.bar.getHeight() * 0.75));
    editing.endDrag();

    AnchorLineModel_V001 line = modelOf(editing).anchorLines().get(0);
    assertEquals("dddddd01", line.end.classId);
    assertEquals(Side_V001.RIGHT, line.end.side);
    assertTrue(line.end.percent);
    assertEquals(75, line.end.offset, DELTA);
  }
}
