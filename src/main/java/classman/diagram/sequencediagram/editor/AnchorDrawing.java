package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Set;

/** The drawing of an anchor line from a note or a link to a lifeline or a message: where it started, where the mouse is,
 * and what it would end at. A target which the note or link is attached to already is no target. */
class AnchorDrawing implements ConnectionDrawing {
  private final AbstractElementModel_V001 from;
  private final Rectangle2D fromFrame;
  private final Set<String> attachedIds;
  private final double tolerance;
  private Point2D at;
  private AnchorTargetPick pick;

  /** @param from the note or link the line starts at
   * @param fromFrame where it is
   * @param attachedIds the IDs of what it is attached to already
   * @param tolerance how far from a line or arrow the mouse may be to be at it */
  AnchorDrawing(AbstractElementModel_V001 from, Rectangle2D fromFrame, Point2D pressedAt, Set<String> attachedIds,
                double tolerance) {
    this.from = from;
    this.fromFrame = fromFrame;
    this.attachedIds = attachedIds;
    this.tolerance = tolerance;
    this.at = pressedAt;
  }

  AbstractElementModel_V001 from() { return from; }

  /** @return the lifeline or message the line would end at, null if the mouse is at none */
  AbstractElementModel_V001 target() { return pick != null ? pick.element : null; }

  @Override
  public void to(Point2D point, SequenceDiagramLayout layout) {
    at = point;
    pick = AnchorTargetPick.at(layout, point, tolerance, attachedIds);
  }

  /** @return the line from the middle of the note or link to the mouse */
  @Override
  public Line2D line() {
    return new Line2D.Double(fromFrame.getCenterX(), fromFrame.getCenterY(), at.getX(), at.getY());
  }

  @Override
  public List<Rectangle2D> frames() {
    return pick != null ? List.of(pick.frame) : List.of();
  }
}
