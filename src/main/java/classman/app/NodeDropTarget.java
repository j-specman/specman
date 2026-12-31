package classman.app;

import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Package_LIMO;

import java.awt.Rectangle;

/** The place in the model tree where dragged nodes would be put: in a package, in front of one of its children or at the
 * end, and what the tree shows of it while the mouse is over it. */
final class NodeDropTarget {
  private final Package_LIMO parent;
  private final AbstractNode_LIMO before;
  private final Rectangle mark;
  private final boolean isOutline;

  /** @param before the child of the package which the nodes are put in front of, null for the end
   * @param mark the area in the tree which shows the place
   * @param isOutline true if the mark is the frame of the row of the package, false if it is a line between rows */
  NodeDropTarget(Package_LIMO parent, AbstractNode_LIMO before, Rectangle mark, boolean isOutline) {
    this.parent = parent;
    this.before = before;
    this.mark = mark;
    this.isOutline = isOutline;
  }

  Package_LIMO parent() {
    return parent;
  }

  /** @return the child of the package which the nodes are put in front of, null for the end */
  AbstractNode_LIMO before() {
    return before;
  }

  Rectangle mark() {
    return mark;
  }

  boolean isOutline() {
    return isOutline;
  }

  /** @return the same place, but in front of another child */
  NodeDropTarget inFrontOf(AbstractNode_LIMO otherBefore) {
    return new NodeDropTarget(parent, otherBefore, mark, isOutline);
  }
}
