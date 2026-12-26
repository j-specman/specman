package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.AttachLineHandleMover;
import classman.diagram.common.render.SceneConnectionLine;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** The dragging of one handle of an anchor line or association class link: everything is done by the
 * {@link AttachLineHandleMover}, which also hangs the end onto another target. */
class AttachLineHandleDrag extends Drag {
  private final AttachLineHandleMover mover;

  AttachLineHandleDrag(AttachLineHandleMover mover) {
    this.mover = mover;
  }

  @Override
  boolean hasMoved() { return mover.hasMoved(); }

  /** @param tolerance how close the point has to come to the line of a neighbor to snap to it, and how close the
   * mouse has to come to a target to hang the end onto it */
  @Override
  void to(Point2D at, double tolerance) {
    mover.to(at, tolerance);
  }

  /** @return where the target is which the dragged end is going to be hung onto, null if it stays on its own */
  @Override
  Rectangle2D connectionTarget() {
    return mover.connectionTarget();
  }

  /** @return the line of the relation which the dragged end is going to be hung onto, null if it is none */
  @Override
  SceneConnectionLine connectionLine() {
    return mover.connectionLine();
  }

  @Override
  void cancel() {
    mover.cancel();
  }
}
