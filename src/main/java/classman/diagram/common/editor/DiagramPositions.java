package classman.diagram.common.editor;

import classman.diagram.common.model.v001.PositionModel_V001;

import java.awt.geom.Point2D;

/** Positions of points which the user puts on the diagram. */
public final class DiagramPositions {

  private DiagramPositions() {}

  /** The position of a point which the user puts at the point: rounded, and not left of or above the top left corner of
   * the diagram, which is at (0, 0). */
  public static PositionModel_V001 within(Point2D point) {
    return new PositionModel_V001(Math.max(0, (int) Math.round(point.getX())),
      Math.max(0, (int) Math.round(point.getY())));
  }
}
