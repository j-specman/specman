package classman.diagram.classdiagram.editor;

import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.LinkArea;

import java.awt.geom.Point2D;
import java.util.Collection;
import java.util.List;

/** The dragging of a link over the diagram. It changes the place of the link as the mouse moves and can put it back.
 * Nothing else in the diagram is touched. */
class LinkDrag extends Drag {
  private final LinkModel_V001 link;
  private final Point2D pressedAt;
  private final int startX;
  private final int startY;
  private boolean hasMoved;

  /** @param startArea where the link is drawn before the drag */
  LinkDrag(LinkArea startArea, Point2D pressedAt) {
    this.link = startArea.link;
    this.pressedAt = pressedAt;
    this.startX = link.x;
    this.startY = link.y;
  }

  @Override
  boolean hasMoved() { return hasMoved; }

  @Override
  Collection<AbstractDiagramElementModel_V001> movedElements() { return List.of(link); }

  /** Puts the link where it is when the mouse is at the given point, but not left of or above the top left corner of the
   * diagram, which is at (0, 0). A link doesn't snap to anything. */
  @Override
  void to(Point2D at, double snapTolerance) {
    hasMoved = true;
    link.x = Math.max(0, (int) Math.round(startX + at.getX() - pressedAt.getX()));
    link.y = Math.max(0, (int) Math.round(startY + at.getY() - pressedAt.getY()));
  }

  @Override
  void cancel() {
    link.x = startX;
    link.y = startY;
    hasMoved = false;
  }
}
