package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceActivationAnchorLayoutTest {
  private static final String DIAGRAM = "lifeline A (11111111) at(40)\nlifeline B (22222222) at(240)\n"
    + "message (aaaaaaa1) 11111111 -> 22222222\n"
    + "return (aaaaaaa2) 22222222 -> 11111111\n"
    + "note (ccccccc1) at(400, 200) width=100 \"x\"\n";
  private static final String BAR = "activation (dddddd01) 22222222 from aaaaaaa1 to aaaaaaa2";
  private static final double DELTA = 0.001;

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();

  private SequenceDiagramLayout layout(String bar, String anchorLine) throws SequenceDiagramParseException {
    return new SequenceDiagramLayouter(new FixedTextMeasurer(), ChangeColors.NONE)
      .laidOut(parser.parse("sequencediagram {\n" + DIAGRAM + bar + "\n" + anchorLine + "\n}"));
  }

  private static Point2D endOf(AnchorLineArea area) {
    int last = area.line.xs.length - 1;
    return new Point2D.Double(area.line.xs[last], area.line.ys[last]);
  }

  /** Without an anchor the line ends at the border of the bar which faces the note, between its top and its bottom. */
  @Test
  void defaultEndOnBorder() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout(BAR, "anchor ccccccc1 -- dddddd01");

    var bar = layout.activationAreas.get(0).bar;
    Point2D end = endOf(layout.anchorLineAreas.get(0));
    assertEquals(bar.getMaxX(), end.getX(), DELTA);
    assertTrue(end.getY() >= bar.getY() && end.getY() <= bar.getMaxY(), "y " + end.getY() + " in " + bar);
  }

  /** A percent on a side is a point of that side, counted from its start. */
  @Test
  void percentEndOnSide() throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout(BAR, "anchor ccccccc1 -- dddddd01 route dddddd01.right@25%");

    var bar = layout.activationAreas.get(0).bar;
    Point2D end = endOf(layout.anchorLineAreas.get(0));
    assertEquals(bar.getMaxX(), end.getX(), DELTA);
    assertEquals(bar.getY() + bar.getHeight() / 4, end.getY(), DELTA);
  }

  /** When the bar gets longer, the point of the line keeps its place relative to the bar. */
  @Test
  void percentEndFollowsBarLength() throws SequenceDiagramParseException {
    String route = "anchor ccccccc1 -- dddddd01 route dddddd01.right@50%";
    SequenceDiagramLayout shortBar = layout(BAR, route);
    SequenceDiagramLayout longBar = layout(BAR + " extend=100", route);

    var shortArea = shortBar.activationAreas.get(0).bar;
    var longArea = longBar.activationAreas.get(0).bar;
    assertTrue(longArea.getHeight() > shortArea.getHeight());
    assertEquals(shortArea.getCenterY(), endOf(shortBar.anchorLineAreas.get(0)).getY(), DELTA);
    assertEquals(longArea.getCenterY(), endOf(longBar.anchorLineAreas.get(0)).getY(), DELTA);
  }
}
