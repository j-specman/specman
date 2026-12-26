package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.OperandArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Comparator;

/** What a point of the diagram is on, as far as fragments go: the border of the box or the pentagon, which select the
 * fragment, and the pentagon and the header rows of the operands, which hold the texts. Of fragments inside of each other
 * the innermost wins. */
final class FragmentHits {
  private FragmentHits() {
  }

  /** @return the innermost fragment whose border is at most the tolerance away from the point, or whose pentagon or a
   * line between two operands the point is on, null if there is none */
  static FragmentArea selectableAt(SequenceDiagramLayout layout, Point2D point, double tolerance) {
    return layout.fragmentAreas.stream()
      .filter(area -> isOnBorder(area.box, point, tolerance) || inflated(area.pentagon, tolerance).contains(point)
        || isOnDivider(area, point, tolerance) || guardAt(area, point) != null)
      .max(Comparator.comparingInt(area -> area.depth))
      .orElse(null);
  }

  /** @return the operand of the fragment whose drawn guard the point is on, null if there is none */
  static OperandArea guardAt(FragmentArea area, Point2D point) {
    return area.operands.stream()
      .filter(operand -> operand.guardArea != null && operand.guardArea.contains(point))
      .findFirst()
      .orElse(null);
  }

  private static boolean isOnDivider(FragmentArea area, Point2D point, double tolerance) {
    return point.getX() >= area.box.x + tolerance && point.getX() <= area.box.getMaxX() - tolerance
      && dividerOf(area, point, tolerance) != null;
  }

  /** @return the line below an operand of the innermost fragment which is at most the tolerance away from the point,
   * between the sides of the box, where dragging changes the height of the operand: the lines between the operands and
   * the bottom edge of the box; null if there is none */
  static OperandDivider dividerAt(SequenceDiagramLayout layout, Point2D point, double tolerance) {
    return layout.fragmentAreas.stream()
      .filter(area -> point.getX() >= area.box.x + tolerance && point.getX() <= area.box.getMaxX() - tolerance)
      .sorted(Comparator.comparingInt((FragmentArea area) -> area.depth).reversed())
      .map(area -> dividerOf(area, point, tolerance))
      .filter(divider -> divider != null)
      .findFirst()
      .orElse(null);
  }

  private static OperandDivider dividerOf(FragmentArea area, Point2D point, double tolerance) {
    for (int i = 0; i < area.operands.size(); i++) {
      OperandDivider divider = new OperandDivider(area, i);
      if (Math.abs(point.getY() - divider.y()) <= tolerance) {
        return divider;
      }
    }
    return null;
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
      if (fragment.stereotypeRow != null && fragment.stereotypeRow.contains(point)) {
        return FragmentTextTarget.stereotypeOf(fragment.fragment, fragment.stereotypeText);
      }
      return new FragmentTextTarget(fragment.fragment, null, fragment.labelTextArea);
    }
    OperandArea placedGuard = guardAt(fragment, point);
    if (placedGuard != null && placedGuard.operand.guardPlace != null) {
      return new FragmentTextTarget(fragment.fragment, placedGuard.operand, placedGuard.guardTextArea);
    }
    for (OperandArea operand : fragment.operands) {
      boolean isPlaced = operand.guardArea != null && operand.operand.guardPlace != null;
      if (!isPlaced && point.getY() >= operand.box.y && point.getY() < operand.contentTop) {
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
