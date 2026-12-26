package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.AnchorLineArea;
import classman.diagram.sequencediagram.render.FragmentArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A note can be attached to a fragment: the line ends at the border of its box. */
class SequenceFragmentAnchorTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) at(240)\n"
    + "  fragment (fffffff1) y=150 alt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=120 { }\n  }\n"
    + "  note (ccccccc1) at(500, 200) width=100 \"placed\"\n}";
  private static final Point2D IN_NOTE = new Point2D.Double(550, 210);
  private static final double TOLERANCE = 4;

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private SequenceDiagramEditing editing(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(source, host);
  }

  private FragmentArea fragmentArea(SequenceDiagramEditing editing) {
    return host.renderer().laidOut(editing.model()).fragmentAreas.get(0);
  }

  private static SequenceDiagramModel_V001 parsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private void draw(SequenceDiagramEditing editing, Point2D to) {
    editing.toggleAnchorTool();
    editing.startDrawing(IN_NOTE, TOLERANCE);
    editing.dragTo(to);
    editing.endDrag();
  }

  /** A line to a fragment ends on the border of its box, on the side which faces the note. */
  @Test
  void lineEndsAtTheBorderOfTheBox() throws SequenceDiagramParseException {
    String withLine = SOURCE.substring(0, SOURCE.length() - 2) + "\n  anchor (ddddddd1) ccccccc1 -- fffffff1\n}";

    SequenceDiagramEditing attached = editing(withLine);

    FragmentArea area = fragmentArea(attached);
    AnchorLineArea line = host.renderer().laidOut(attached.model()).anchorLineAreas.get(0);
    int last = line.line.xs.length - 1;
    assertEquals(area.box.getMaxX(), line.line.xs[last], 0.5);
    assertTrue(line.line.ys[last] >= area.box.y && line.line.ys[last] <= area.box.getMaxY());
  }

  /** The anchor tool ends at the pentagon of a fragment and adds the line, which names the fragment. */
  @Test
  void drawnToPentagon() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(SOURCE);
    FragmentArea area = fragmentArea(editing);

    draw(editing, new Point2D.Double(area.pentagon.getCenterX(), area.pentagon.getCenterY()));

    AnchorLineModel_V001 line = parsed(editing).anchorLines().get(0);
    assertEquals("ccccccc1", line.startId);
    assertEquals("fffffff1", line.targetId);
    assertEquals(1, host.reportedCount());
  }

  /** The room inside of a fragment is no target, so a press there ends nothing. */
  @Test
  void insideOfTheBoxIsNoTarget() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(SOURCE);
    FragmentArea area = fragmentArea(editing);

    draw(editing, new Point2D.Double(area.box.getCenterX(), area.box.getMaxY() - 20));

    assertTrue(parsed(editing).anchorLines().isEmpty());
    assertEquals(0, host.reportedCount());
  }

  /** The line goes along with the fragment which is deleted. */
  @Test
  void lineGoesWithTheFragment() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(SOURCE);
    FragmentArea area = fragmentArea(editing);
    draw(editing, new Point2D.Double(area.pentagon.getCenterX(), area.pentagon.getCenterY()));
    editing.selectAt(new Point2D.Double(area.pentagon.getCenterX(), area.pentagon.getCenterY()), TOLERANCE);

    editing.deleteSelected();

    assertTrue(parsed(editing).anchorLines().isEmpty());
    assertTrue(parsed(editing).fragments().isEmpty());
  }

  /** An anchor in the route fixes the end at a point of the border of the box. */
  @Test
  void fixedEndOnTheBox() throws SequenceDiagramParseException {
    String fixed = SOURCE.substring(0, SOURCE.length() - 2)
      + "\n  anchor (ddddddd1) ccccccc1 -- fffffff1 route (400, 230) fffffff1.right@10\n}";

    SequenceDiagramEditing editing = editing(fixed);

    AnchorLineArea line = host.renderer().laidOut(editing.model()).anchorLineAreas.get(0);
    int last = line.line.xs.length - 1;
    FragmentArea area = fragmentArea(editing);
    assertEquals(area.box.getMaxX(), line.line.xs[last], 0.5);
    assertEquals(area.box.y + 10, line.line.ys[last], 0.5);
  }
}
