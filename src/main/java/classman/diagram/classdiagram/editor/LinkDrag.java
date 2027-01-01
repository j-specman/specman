package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.LinkMove;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.common.render.LinkArea;

import java.awt.geom.Point2D;
import java.util.Collection;
import java.util.List;

/** The dragging of a link over the diagram. It changes the place of the link as the mouse moves and can put it back.
 * Nothing else in the diagram is touched. */
class LinkDrag extends Drag {
  private final LinkArea startArea;
  private final LinkMove move;

  /** @param startArea where the link is drawn before the drag */
  LinkDrag(LinkArea startArea, Point2D pressedAt) {
    this.startArea = startArea;
    this.move = new LinkMove(startArea.link, pressedAt);
  }

  @Override
  boolean hasMoved() { return move.hasMoved(); }

  @Override
  Collection<AbstractDiagramElementModel_V001> movedElements() { return List.of(startArea.link); }

  @Override
  void to(Point2D at, double snapTolerance) {
    move.to(at);
  }

  @Override
  void cancel() {
    move.cancel();
  }
}
