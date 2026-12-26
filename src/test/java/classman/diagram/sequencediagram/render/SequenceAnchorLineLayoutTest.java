package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceAnchorLineLayoutTest {
  private static final String DIAGRAM = "lifeline A (aaaaaaa1) at(40)\nlifeline B (bbbbbbb1) at(240)\n"
    + "message (eeeeeee1) aaaaaaa1 -> bbbbbbb1 \"hi\"\n";
  private static final double DELTA = 0.001;

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();

  private SequenceDiagramLayout layout(String elements) throws SequenceDiagramParseException {
    return new SequenceDiagramLayouter(new FixedTextMeasurer(), ChangeColors.NONE)
      .laidOut(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  private static Point2D.Double endOf(AnchorLineArea area) {
    int last = area.line.xs.length - 1;
    return new Point2D.Double(area.line.xs[last], area.line.ys[last]);
  }

  /** A line to a message ends on its arrow, at the x of the middle of the note. */
  @Test
  void messageAtMiddleOfNote() throws Exception {
    SequenceDiagramLayout layout = layout(DIAGRAM + "note (ccccccc1) at(140, 200) width=60 \"x\"\n"
      + "anchor ccccccc1 -- eeeeeee1");

    Point2D.Double end = endOf(layout.anchorLineAreas.get(0));
    assertEquals(170, end.x, DELTA);
    assertEquals(layout.messageAreas.get(0).arrowY, end.y, DELTA);
  }

  /** A note beyond the end of the arrow leaves the line at the end of the arrow. */
  @Test
  void messageEndsKeepTheLine() throws Exception {
    SequenceDiagramLayout layout = layout(DIAGRAM + "note (ccccccc1) at(500, 60) width=60 \"x\"\n"
      + "anchor ccccccc1 -- eeeeeee1");

    assertEquals(240, endOf(layout.anchorLineAreas.get(0)).x, DELTA);
  }

  /** A note not below the head of a lifeline is attached to the head. */
  @Test
  void headForNoteAtItsHeight() throws Exception {
    SequenceDiagramLayout layout = layout(DIAGRAM + "note (ccccccc1) at(400, -60) width=60 \"x\"\n"
      + "anchor ccccccc1 -- bbbbbbb1");

    Rectangle2D.Double head = layout.lifelineAreas.get(1).head;
    Point2D.Double end = endOf(layout.anchorLineAreas.get(0));
    assertTrue(end.y <= head.getMaxY() + DELTA, "end " + end);
    assertTrue(head.x - DELTA <= end.x && end.x <= head.getMaxX() + DELTA, "end " + end);
  }

  /** A note below the head is attached to the line of the lifeline at the height of its middle. */
  @Test
  void lineAtHeightOfNoteMiddle() throws Exception {
    String anchor = "note (ccccccc1) at(300, 0) width=60 \"x\"\nanchor ccccccc1 -- aaaaaaa1";
    double noteHeight = layout("lifeline A (aaaaaaa1) at(40)\n" + anchor).noteAreas.get(0).frame.height;
    double headBottom = layout("lifeline A (aaaaaaa1) at(40)").lifelineAreas.get(0).head.getMaxY();
    int middle = (int) Math.round(headBottom + 10);

    SequenceDiagramLayout layout = layout("lifeline A (aaaaaaa1) at(40)\nnote (ccccccc1) at(300, "
      + Math.round(middle - noteHeight / 2) + ") width=60 \"x\"\nanchor ccccccc1 -- aaaaaaa1");

    Point2D.Double end = endOf(layout.anchorLineAreas.get(0));
    assertEquals(layout.lifelineAreas.get(0).centerX(), end.x, DELTA);
    assertEquals(layout.noteAreas.get(0).frame.getCenterY(), end.y, 1);
  }

  /** The line does not go below the end of the line of the lifeline. */
  @Test
  void lineEndLimitsTheAnchor() throws Exception {
    SequenceDiagramLayout layout = layout(DIAGRAM + "note (ccccccc1) at(400, 1000) width=60 \"x\"\n"
      + "anchor ccccccc1 -- bbbbbbb1");

    assertEquals(layout.lifelineAreas.get(1).lineBottom, endOf(layout.anchorLineAreas.get(0)).y, DELTA);
  }

  /** The scene covers the line. */
  @Test
  void sceneCoversLine() throws Exception {
    SequenceDiagramLayout layout = layout(DIAGRAM + "note (ccccccc1) at(400, 1000) width=60 \"x\"\n"
      + "anchor ccccccc1 -- bbbbbbb1");

    assertTrue(layout.scene.y + layout.scene.height >= layout.noteAreas.get(0).frame.getMaxY());
  }

  /** The line is found near it and not far from it, and areaOf finds it by its model. */
  @Test
  void lineFoundNearIt() throws Exception {
    SequenceDiagramLayout layout = layout(DIAGRAM + "note (ccccccc1) at(500, 60) width=60 \"x\"\n"
      + "anchor ccccccc1 -- eeeeeee1");

    AnchorLineArea area = layout.anchorLineAreas.get(0);
    Point2D.Double middle = new Point2D.Double((area.line.xs[0] + area.line.xs[1]) / 2,
      (area.line.ys[0] + area.line.ys[1]) / 2);
    assertEquals(area, layout.anchorLineAreaAt(new Point2D.Double(middle.x + 2, middle.y), 4));
    assertNull(layout.anchorLineAreaAt(new Point2D.Double(middle.x, middle.y + 300), 4));
    assertNotNull(layout.areaOf(area.anchorLine));
  }

  /** An added line has a thick line of the color of its change set under its dashed one. */
  @Test
  void addedLineHasUnderlay() throws Exception {
    SequenceDiagramLayout plain = layout(DIAGRAM + "note (ccccccc1) \"x\"\nanchor ccccccc1 -- eeeeeee1");
    SequenceDiagramLayout added = layout(DIAGRAM + "note (ccccccc1) \"x\"\n"
      + "anchor change(added, yellow) ccccccc1 -- eeeeeee1");

    assertEquals(polylines(plain) + 1, polylines(added));
  }

  /** A line from a note which doesn't exist, or to a target which doesn't, can't be drawn. */
  @Test
  void unknownIdsRefused() {
    assertThrows(IllegalArgumentException.class, () -> layout(DIAGRAM + "anchor ccccccc1 -- eeeeeee1"));
    assertThrows(IllegalArgumentException.class,
      () -> layout(DIAGRAM + "note (ccccccc1) \"x\"\nanchor ccccccc1 -- 99999999"));
  }

  private static long polylines(SequenceDiagramLayout layout) {
    return layout.scene.elements.stream().filter(ScenePolyline.class::isInstance).count();
  }
}
