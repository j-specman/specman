package classman.diagram.common.editor;

import classman.diagram.common.model.v001.AnchorModel_V001;
import classman.diagram.common.render.AnchorGeometry;
import classman.diagram.common.render.BoxGeometry;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** Keeps the end of a line which is fixed on a side of a box from running through that box. */
public final class AnchorRepair {

  private AnchorRepair() {}

  /** @param area where the box is which the anchor is fixed on
   * @param neighbor the next point of the line, a waypoint or the other end
   * @return the anchor itself if the line leaves the box properly, or an anchor where the line enters the box */
  public static AnchorModel_V001 repaired(AnchorModel_V001 anchor, Rectangle2D area, Point2D neighbor) {
    if (anchor == null || anchor.center || anchor.isOnLine()) {
      return anchor;
    }
    Point2D endPoint = AnchorGeometry.sidePoint(area, anchor);
    Point2D entry = BoxGeometry.entryIntoInterior(area, neighbor, endPoint);
    return entry != null ? AnchorGeometry.nearestAnchor(anchor.classId, area, entry) : anchor;
  }
}
