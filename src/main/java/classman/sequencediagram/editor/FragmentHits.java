package classman.sequencediagram.editor;

import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.OperandArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Comparator;

/** What a point of the diagram is on, as far as fragments go: the border of the box or the pentagon, which select the
 * fragment, and the pentagon and the header rows of the operands, which hold the texts. Of fragments inside of each other
 * the innermost wins. */
final class FragmentHits {
  private FragmentHits() {
  }

  /** @return the innermost fragment whose border is at most the tolerance away from the point, or whose pentagon the
   * point is on, null if there is none */
  static FragmentArea selectableAt(SequenceDiagramLayout layout, Point2D point, double tolerance) {
    return layout.fragmentAreas.stream()
      .filter(area -> isOnBorder(area.box, point, tolerance) || inflated(area.pentagon, tolerance).contains(point))
      .max(Comparator.comparingInt(area -> area.depth))
      .orElse(null);
  }

  /** @return the innermost fragment whose bottom edge is at most the tolerance away from the point, between its sides,
   * where dragging changes the height of the box; null if there is none */
  static FragmentArea bottomAt(SequenceDiagramLayout layout, Point2D point, double tolerance) {
    return layout.fragmentAreas.stream()
      .filter(area -> Math.abs(point.getY() - area.box.getMaxY()) <= tolerance
        && point.getX() >= area.box.x + tolerance && point.getX() <= area.box.getMaxX() - tolerance)
      .max(Comparator.comparingInt(area -> area.depth))
      .orElse(null);
  }

  /** @return the text which is at the point: the free text of the fragment if the point is on its pentagon, the guard of
   * an operand if it is in the header row of the operand, in the innermost fragment whose box holds the point; null if
   * there is none */
  static FragmentTextTarget textAt(SequenceDiagramLayout layout, Point2D point) {
    FragmentArea fragment = layout.fragmentAreas.stream()
      .filter(area -> area.box.contains(point))
      .max(Comparator.comparingInt(area -> area.depth))
      .orElse(null);
    if (fragment == null) {
      return null;
    }
    if (fragment.pentagon.contains(point)) {
      return new FragmentTextTarget(fragment.fragment, null, fragment.labelTextArea);
    }
    for (OperandArea operand : fragment.operands) {
      if (point.getY() >= operand.box.y && point.getY() < operand.contentTop) {
        return new FragmentTextTarget(fragment.fragment, operand.operand, operand.guardTextArea);
      }
    }
    return null;
  }

  private static boolean isOnBorder(Rectangle2D.Double box, Point2D point, double tolerance) {
    return inflated(box, tolerance).contains(point) && !inflated(box, -tolerance).contains(point);
  }

  private static Rectangle2D.Double inflated(Rectangle2D rectangle, double amount) {
    return new Rectangle2D.Double(rectangle.getX() - amount, rectangle.getY() - amount,
      rectangle.getWidth() + 2 * amount, rectangle.getHeight() + 2 * amount);
  }
}
