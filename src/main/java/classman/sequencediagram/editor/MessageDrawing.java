package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.render.LifelineArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** The drawing of a message from one lifeline to another with the mouse: where it started, where the mouse is, and
 * which other lifeline it would end at. */
class MessageDrawing implements ConnectionDrawing {
  private final MessageKind_V001 kind;
  private final LifelineArea from;
  private final Point2D pressedAt;
  private final double tolerance;
  private Point2D at;
  private LifelineArea target;

  /** @param tolerance how far from the line of a lifeline the mouse may be to be at it */
  MessageDrawing(MessageKind_V001 kind, LifelineArea from, Point2D pressedAt, double tolerance) {
    this.kind = kind;
    this.from = from;
    this.pressedAt = pressedAt;
    this.tolerance = tolerance;
    this.at = pressedAt;
  }

  MessageKind_V001 kind() { return kind; }

  LifelineModel_V001 from() { return from.lifeline; }

  /** @return the lifeline the message would end at, null if the mouse is at none, or at the one it started at: a message
   * from a lifeline to itself isn't supported yet */
  LifelineModel_V001 target() { return target != null ? target.lifeline : null; }

  @Override
  public void to(Point2D point, SequenceDiagramLayout layout) {
    at = point;
    LifelineArea hit = layout.areaAt(point, tolerance);
    target = hit != null && hit.lifeline != from.lifeline ? hit : null;
  }

  /** @return the line from the lifeline the message starts at to the mouse */
  @Override
  public Line2D line() {
    return new Line2D.Double(from.centerX(), pressedAt.getY(), at.getX(), at.getY());
  }

  /** @return the frame around the head of the lifeline the message would end at, none if there is none */
  @Override
  public List<Rectangle2D> frames() {
    return target != null ? List.of(target.head) : List.of();
  }
}
