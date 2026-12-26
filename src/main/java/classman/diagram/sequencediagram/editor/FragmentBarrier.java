package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.OperandArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.Comparator;
import java.util.List;

/** What the fragments mean for a message which is drawn at a y from a start x (rule 18 of the editor specification): the
 * arrow lies inside of the innermost fragment whose box holds the start, between its sides, or outside of all of them.
 * A box at the same height which the start is beside is no place for the arrow: the message stays beside it, and its
 * line stops a gap before the box. The sides of the box are a barrier, a line which is drawn stops there. Nothing is
 * drawn in the header row of an operand. */
final class FragmentBarrier {
  private final double y;
  /** The innermost fragment whose box holds the start, null if there is none. */
  private final FragmentArea innermost;
  /** Where the line may reach to the left and to the right of the start. */
  private final double leastX;
  private final double mostX;

  /** @param y the y of the arrow as the message will have it, a whole number, so that what is decided here is what the
   * insertion sees
   * @param startX where the arrow starts: the middle of a lifeline, or the dot of a found message */
  FragmentBarrier(SequenceDiagramLayout layout, double y, double startX) {
    this.y = y;
    List<FragmentArea> atY = layout.fragmentAreas.stream()
      .filter(area -> y >= area.box.y && y <= area.box.getMaxY()).toList();
    this.innermost = atY.stream().filter(area -> holdsX(area, startX))
      .max(Comparator.comparingInt(area -> area.depth)).orElse(null);
    double least = innermost == null ? Double.NEGATIVE_INFINITY : innermost.box.x;
    double most = innermost == null ? Double.POSITIVE_INFINITY : innermost.box.getMaxX();
    for (FragmentArea area : atY) {
      if (area.box.getMaxX() < startX) {
        least = Math.max(least, area.box.getMaxX() + FragmentArea.TOP_GAP);
      }
      else if (area.box.x > startX) {
        most = Math.min(most, area.box.x - FragmentArea.TOP_GAP);
      }
    }
    this.leastX = least;
    this.mostX = most;
  }

  private static boolean holdsX(FragmentArea area, double x) {
    return x >= area.box.x && x <= area.box.getMaxX();
  }

  /** @return true if the start is in the box of a fragment, where a message goes into an operand */
  boolean isInsideOfFragment() {
    return innermost != null;
  }

  /** @return the y of the arrow */
  double y() {
    return y;
  }

  /** @return true if a message can start at the x, which is the middle of a lifeline: the x is where a line may be, and
   * the y is below the header row of the operand it is in. Beside the boxes of fragments it always can. */
  boolean allowsStartAt(double x) {
    return reaches(x) && (innermost == null || innermost.operands.stream().noneMatch(this::isInHeaderRow));
  }

  /** @return true if the x is where the line of a message may end: inside of the box it starts in, if there is one, and
   * not in or behind the box of a fragment which it is beside */
  boolean reaches(double x) {
    return x >= leastX && x <= mostX;
  }

  /** @return the x, or the side of the box if it is further out, where the line stops */
  double clamp(double x) {
    return Math.max(leastX, Math.min(x, mostX));
  }

  private boolean isInHeaderRow(OperandArea operand) {
    return y >= operand.box.y && y < operand.contentTop;
  }
}
