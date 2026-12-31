package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.shape.ShapeDrag;

import java.awt.geom.Point2D;

/** The dragging of a free box (moving it, changing its size or its radius), which the editor of the class diagram holds
 * like its other drags. Nothing else in the diagram is touched. */
class FreeBoxDrag extends Drag {
  private final ShapeDrag drag;

  FreeBoxDrag(ShapeDrag drag) {
    this.drag = drag;
  }

  @Override
  boolean hasMoved() { return drag.hasMoved(); }

  @Override
  void to(Point2D at, double snapTolerance) {
    drag.to(at, false);
  }

  @Override
  void cancel() {
    drag.cancel();
  }
}
