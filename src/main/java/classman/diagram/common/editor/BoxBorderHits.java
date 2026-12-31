package classman.diagram.common.editor;

import classman.diagram.common.render.shape.ShapeLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** Finds the box which a press selects in a diagram where boxes lie below the other parts: only the border and the text
 * of a box count, its inside is empty ground, so a large box doesn't take the diagram away. */
public final class BoxBorderHits {
  private BoxBorderHits() {}

  /** @param boxes the laid out boxes in the order they are drawn, the last one is on top
   * @param tolerance how far from the frame the border band reaches, to each side
   * @return the topmost box whose border or text is at the point, null if there is none */
  public static ShapeLayout at(List<ShapeLayout> boxes, Point2D point, double tolerance) {
    for (int i = boxes.size() - 1; i >= 0; i--) {
      if (isOnBorder(boxes.get(i).frame, point, tolerance) || isOnText(boxes.get(i), point)) {
        return boxes.get(i);
      }
    }
    return null;
  }

  private static boolean isOnBorder(Rectangle2D frame, Point2D point, double tolerance) {
    Rectangle2D outer = grown(frame, tolerance);
    Rectangle2D inner = grown(frame, -tolerance);
    boolean isInInner = inner.getWidth() > 0 && inner.getHeight() > 0 && inner.contains(point);
    return outer.contains(point) && !isInInner;
  }

  private static boolean isOnText(ShapeLayout box, Point2D point) {
    boolean hasText = box.shape.text != null && !box.shape.text.isEmpty();
    return hasText && box.textBlock.contains(point);
  }

  private static Rectangle2D grown(Rectangle2D frame, double amount) {
    return new Rectangle2D.Double(frame.getX() - amount, frame.getY() - amount, frame.getWidth() + 2 * amount,
      frame.getHeight() + 2 * amount);
  }
}
