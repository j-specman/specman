package classman.diagram.common.editor;

import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import java.awt.Point;
import java.awt.geom.Point2D;

/** Where something which was dropped on the screen lands in the diagram. */
public final class DropPoint {
  private DropPoint() {
  }

  /** @return the point of the diagram, in whole units, which is at the point on the screen, null if that is not on the
   * visible part of the diagram */
  public static Point diagramPointOf(JScrollPane scrollPane, DiagramCanvas canvas, Point screenPoint) {
    JViewport viewport = scrollPane.getViewport();
    Point inViewport = new Point(screenPoint);
    SwingUtilities.convertPointFromScreen(inViewport, viewport);
    if (!viewport.contains(inViewport)) {
      return null;
    }
    Point inCanvas = new Point(screenPoint);
    SwingUtilities.convertPointFromScreen(inCanvas, canvas);
    Point2D inDiagram = canvas.toDiagram(inCanvas);
    return new Point((int) Math.round(inDiagram.getX()), (int) Math.round(inDiagram.getY()));
  }
}
