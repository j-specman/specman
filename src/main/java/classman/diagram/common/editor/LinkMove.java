package classman.diagram.common.editor;

import classman.diagram.common.model.v001.LinkModel_V001;

import java.awt.geom.Point2D;

/** The moving of a link over the diagram by the mouse or the keys: it follows the mouse by the distance it has moved,
 * but stays inside the top left corner of the diagram, which is at (0, 0), and can be put back. A link doesn't snap to
 * anything. */
public final class LinkMove {
  private final LinkModel_V001 link;
  private final Point2D pressedAt;
  private final int startX;
  private final int startY;
  private boolean hasMoved;

  public LinkMove(LinkModel_V001 link, Point2D pressedAt) {
    this.link = link;
    this.pressedAt = pressedAt;
    this.startX = link.x;
    this.startY = link.y;
  }

  /** @return true once the first move has changed the place of the link */
  public boolean hasMoved() { return hasMoved; }

  /** Puts the link where it is when the mouse is at the given point. */
  public void to(Point2D at) {
    hasMoved = true;
    link.x = Math.max(0, (int) Math.round(startX + at.getX() - pressedAt.getX()));
    link.y = Math.max(0, (int) Math.round(startY + at.getY() - pressedAt.getY()));
  }

  /** Puts the link back where it was before the first move. */
  public void cancel() {
    link.x = startX;
    link.y = startY;
    hasMoved = false;
  }
}
