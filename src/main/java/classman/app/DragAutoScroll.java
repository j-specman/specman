package classman.app;

import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.function.Consumer;

/** Scrolls the tree while something is dragged over it and the mouse stays near its upper or lower edge, or beyond it
 * while it is still beside the tree, since the tree itself only scrolls for the drag of a selection. The speed is the same
 * everywhere. */
final class DragAutoScroll {
  private static final int EDGE = 24;
  private static final int STEP = 14;
  private static final int DELAY_MILLIS = 40;

  private final JTree tree;
  private final Consumer<Point> scrolled;
  private final Timer timer = new Timer(DELAY_MILLIS, event -> scrollOnce());
  private Point screenPoint;

  /** @param scrolled is run with the screen point of the mouse after the tree has scrolled, so that the mark of the place
   * where the drag would end can follow */
  DragAutoScroll(JTree tree, Consumer<Point> scrolled) {
    this.tree = tree;
    this.scrolled = scrolled;
  }

  /** Tells where the mouse is, and starts scrolling if it isn't yet. */
  void follow(Point mouseOnScreen) {
    screenPoint = mouseOnScreen;
    if (!timer.isRunning()) {
      timer.start();
    }
  }

  void stop() {
    timer.stop();
    screenPoint = null;
  }

  private void scrollOnce() {
    if (screenPoint == null) {
      return;
    }
    Point inTree = new Point(screenPoint);
    SwingUtilities.convertPointFromScreen(inTree, tree);
    Rectangle visible = tree.getVisibleRect();
    if (inTree.x < visible.x || inTree.x >= visible.x + visible.width) {
      return;
    }
    if (inTree.y < visible.y + EDGE) {
      tree.scrollRectToVisible(new Rectangle(visible.x, visible.y - STEP, visible.width, STEP));
    }
    else if (inTree.y > visible.y + visible.height - EDGE) {
      tree.scrollRectToVisible(new Rectangle(visible.x, visible.y + visible.height, visible.width, STEP));
    }
    else {
      return;
    }
    scrolled.accept(screenPoint);
  }
}
