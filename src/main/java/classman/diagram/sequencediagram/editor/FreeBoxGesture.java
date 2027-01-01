package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.shape.ShapeDrag;

import java.awt.geom.Point2D;
import java.util.List;

/** The dragging of free boxes (moving them, changing the size or the radius of one), which the editor of the sequence
 * diagram holds like its other drags. Nothing else in the diagram is touched: boxes are where the user put them, the
 * rows of the time don't move them. */
class FreeBoxGesture implements DiagramGesture {
  private final List<ShapeDrag> drags;

  FreeBoxGesture(List<ShapeDrag> drags) {
    this.drags = List.copyOf(drags);
  }

  @Override
  public boolean hasMoved() {
    return drags.stream().anyMatch(ShapeDrag::hasMoved);
  }

  @Override
  public void to(Point2D at) {
    drags.forEach(drag -> drag.to(at, false));
  }

  @Override
  public void cancel() {
    drags.forEach(ShapeDrag::cancel);
  }
}
