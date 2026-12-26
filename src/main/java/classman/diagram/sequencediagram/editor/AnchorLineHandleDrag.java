package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.AttachLineHandleMover;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** The dragging of one handle of an anchor line: the work is done by the {@link AttachLineHandleMover}, which also hangs
 * the end onto another lifeline or message while the mouse is on one. */
class AnchorLineHandleDrag implements DiagramGesture {
  private final AttachLineHandleMover mover;
  private final double snapTolerance;

  /** @param snapTolerance how close the dragged point has to come to the line of a neighbor to snap to it */
  AnchorLineHandleDrag(AttachLineHandleMover mover, double snapTolerance) {
    this.mover = mover;
    this.snapTolerance = snapTolerance;
  }

  @Override
  public boolean hasMoved() { return mover.hasMoved(); }

  @Override
  public void to(Point2D at) {
    mover.to(at, snapTolerance);
  }

  @Override
  public Rectangle2D connectionTarget() { return mover.connectionTarget(); }

  @Override
  public void cancel() {
    mover.cancel();
  }
}
