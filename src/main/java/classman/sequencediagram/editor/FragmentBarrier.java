package classman.sequencediagram.editor;

import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.OperandArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;
import java.util.Comparator;

/** What the fragments mean for a message which is drawn at a y (rule 18 of the editor specification): the arrow lies
 * inside of the innermost fragment whose box is at that y, between its sides, or outside of all of them. The sides of
 * the box are a barrier, a line which is drawn stops there. Nothing is drawn in the header row of an operand. */
final class FragmentBarrier {
  private final double y;
  /** The innermost fragment at the y, null if there is none. */
  private final FragmentArea innermost;

  /** @param y the y of the arrow as the message will have it, a whole number, so that what is decided here is what the
   * insertion sees */
  FragmentBarrier(SequenceDiagramLayout layout, double y) {
    this.y = y;
    this.innermost = layout.fragmentAreas.stream()
      .filter(area -> y >= area.box.y && y <= area.box.getMaxY())
      .max(Comparator.comparingInt(area -> area.depth))
      .orElse(null);
  }

  /** @return true if the y is in the box of a fragment, where a message goes into an operand */
  boolean isInsideOfFragment() {
    return innermost != null;
  }

  /** @return the y of the arrow */
  double y() {
    return y;
  }

  /** @return true if a message can start at the x, which is the middle of a lifeline: the x is inside of the box, and the
   * y is below the header row of its operand. Without a fragment at the y it always can. */
  boolean allowsStartAt(double x) {
    if (innermost == null) {
      return true;
    }
    return reaches(x) && innermost.operands.stream().noneMatch(this::isInHeaderRow);
  }

  /** @return true if the x is where the line of a message may end: inside of the box, if there is one */
  boolean reaches(double x) {
    return innermost == null || (x >= innermost.box.x && x <= innermost.box.getMaxX());
  }

  /** @return the x, or the side of the box if it is further out, where the line stops */
  double clamp(double x) {
    if (innermost == null) {
      return x;
    }
    Rectangle2D.Double box = innermost.box;
    return Math.max(box.x, Math.min(x, box.getMaxX()));
  }

  private boolean isInHeaderRow(OperandArea operand) {
    return y >= operand.box.y && y < operand.contentTop;
  }
}
