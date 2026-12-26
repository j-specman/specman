package classman.diagram.common.render;

import classman.diagram.common.model.v001.AnchorModel_V001;
import classman.diagram.common.model.v001.Side_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnchorGeometryTest {
  private final Rectangle2D.Double box = new Rectangle2D.Double(100, 200, 10, 80);

  /** A percent on a side counts from the start of the side, so it moves with the side when the box is resized. */
  @Test
  void percentOnSideFollowsLength() {
    AnchorModel_V001 anchor = AnchorModel_V001.onSidePercent("a1", Side_V001.RIGHT, 25);

    assertEquals(new Point2D.Double(110, 220), AnchorGeometry.sidePoint(box, anchor));
    assertEquals(new Point2D.Double(110, 250), AnchorGeometry.sidePoint(new Rectangle2D.Double(100, 200, 10, 200), anchor));
  }

  /** A pixel offset stays a pixel offset. */
  @Test
  void pixelOffsetUnchanged() {
    AnchorModel_V001 anchor = new AnchorModel_V001("a1", Side_V001.LEFT, 25);

    assertEquals(new Point2D.Double(100, 225), AnchorGeometry.sidePoint(box, anchor));
  }
}
