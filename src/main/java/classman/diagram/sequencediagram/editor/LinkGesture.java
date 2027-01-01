package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.LinkMove;
import classman.diagram.common.model.v001.LinkModel_V001;

import java.awt.geom.Point2D;

/** The dragging of one link over the diagram. It changes the place of the link as the mouse moves and can put it back.
 * Nothing else in the diagram is touched. */
class LinkGesture implements DiagramGesture {
  private final LinkMove move;

  LinkGesture(LinkModel_V001 link, Point2D pressedAt) {
    this.move = new LinkMove(link, pressedAt);
  }

  @Override
  public boolean hasMoved() { return move.hasMoved(); }

  @Override
  public void to(Point2D at) {
    move.to(at);
  }

  @Override
  public void cancel() {
    move.cancel();
  }
}
