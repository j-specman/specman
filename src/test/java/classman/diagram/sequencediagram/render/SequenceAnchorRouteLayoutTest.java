package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SequenceAnchorRouteLayoutTest {
  private static final String DIAGRAM = "lifeline A (aaaaaaa1) at(40)\nlifeline B (bbbbbbb1) at(240)\n"
    + "message (eeeeeee1) aaaaaaa1 -> bbbbbbb1 \"hi\"\n"
    + "note (ccccccc1) at(400, 200) width=100 \"x\"\n";
  private static final double DELTA = 0.001;

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();

  private SequenceDiagramLayout layout(String anchorLine) throws SequenceDiagramParseException {
    return new SequenceDiagramLayouter(new FixedTextMeasurer(), ChangeColors.NONE)
      .laidOut(parser.parse("sequencediagram {\n" + DIAGRAM + anchorLine + "\n}"));
  }

  private static Point2D point(AnchorLineArea area, int index) {
    return new Point2D.Double(area.line.xs[index], area.line.ys[index]);
  }

  private static Point2D endOf(AnchorLineArea area) {
    return point(area, area.line.xs.length - 1);
  }

  private static void assertPoint(double x, double y, Point2D actual) {
    assertEquals(x, actual.getX(), DELTA, "x of " + actual);
    assertEquals(y, actual.getY(), DELTA, "y of " + actual);
  }

  /** The line leads over the waypoints in their order, from the note to the target. */
  @Test
  void overWaypoints() throws SequenceDiagramParseException {
    AnchorLineArea area = layout("anchor ccccccc1 -- bbbbbbb1 route (300, 250) (300, 100)").anchorLineAreas.get(0);

    assertEquals(4, area.line.xs.length);
    assertPoint(300, 250, point(area, 1));
    assertPoint(300, 100, point(area, 2));
  }

  /** A fixed start is the point of the border of the note which the anchor gives. */
  @Test
  void fixedStart() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("anchor ccccccc1 -- bbbbbbb1 route ccccccc1.right@10");

    var frame = layout.noteAreas.get(0).frame;
    assertPoint(frame.getMaxX(), frame.getY() + 10, point(layout.anchorLineAreas.get(0), 0));
  }

  /** A fixed end on a lifeline can be a point of the border of its head. */
  @Test
  void fixedEndOnHead() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("anchor ccccccc1 -- bbbbbbb1 route bbbbbbb1.bottom@20");

    var head = layout.lifelineAreas.get(1).head;
    assertPoint(head.getX() + 20, head.getMaxY(), endOf(layout.anchorLineAreas.get(0)));
  }

  /** A fixed end on a lifeline can be a point of its dashed line, given in percent of the length below the head. */
  @Test
  void fixedEndOnLine() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("anchor ccccccc1 -- bbbbbbb1 route bbbbbbb1@50%");

    LifelineArea lifeline = layout.lifelineAreas.get(1);
    double middle = (lifeline.head.getMaxY() + lifeline.lineBottom) / 2;
    assertPoint(lifeline.centerX(), middle, endOf(layout.anchorLineAreas.get(0)));
  }

  /** A fixed end on a message is a point of its arrow, given in percent of its length from its start. */
  @Test
  void fixedEndOnMessage() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("anchor ccccccc1 -- eeeeeee1 route eeeeeee1@25%");

    MessageArea message = layout.messageAreas.get(0);
    assertPoint(message.fromX + (message.toX - message.fromX) / 4, message.arrowY,
      endOf(layout.anchorLineAreas.get(0)));
  }

  /** An anchor which doesn't fit the target, a side on a message, is ignored: the end is computed as without it. */
  @Test
  void anchorWhichDoesNotFitIsIgnored() throws SequenceDiagramParseException {
    Point2D computed = endOf(layout("anchor ccccccc1 -- eeeeeee1").anchorLineAreas.get(0));

    Point2D ignored = endOf(layout("anchor ccccccc1 -- eeeeeee1 route eeeeeee1.top@10").anchorLineAreas.get(0));

    assertPoint(computed.getX(), computed.getY(), ignored);
  }

  /** The scene covers the waypoints. */
  @Test
  void sceneCoversWaypoints() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout("anchor ccccccc1 -- bbbbbbb1 route (900, 700)");

    assertEquals(true, layout.scene.x + layout.scene.width >= 900);
    assertEquals(true, layout.scene.y + layout.scene.height >= 700);
  }
}
