package classman.diagram.common.editor;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;

/** Where a window opens: as near as possible to the thing it belongs to, but always completely on the screen if it
 * fits there. Being seen completely wins over being near. */
public final class WindowPlacement {
  /** The least size of the window of a diagram editor, the same for every kind of diagram, so that the palette is seen
   * completely. */
  public static final int MIN_EDITOR_WIDTH = 900;
  public static final int MIN_EDITOR_HEIGHT = 650;

  private WindowPlacement() {}

  /** @param size the size the window would like to have
   * @param anchor the area on the screen the window belongs to, which the window is centered on if it can be
   * @param usableScreen the part of the screen without task bars and the like
   * @return the bounds of the window: no larger than the screen and, if there is room, within the screen */
  static Rectangle of(Dimension size, Rectangle anchor, Rectangle usableScreen) {
    int width = Math.min(size.width, usableScreen.width);
    int height = Math.min(size.height, usableScreen.height);
    int x = within(anchor.x + (anchor.width - width) / 2, usableScreen.x, usableScreen.width - width);
    int y = within(anchor.y + (anchor.height - height) / 2, usableScreen.y, usableScreen.height - height);
    return new Rectangle(x, y, width, height);
  }

  /** Puts the dialog, which has its size already, near the visible part of the owner, but completely within the usable
   * part of its screen.
   * @param scrollPane the one in the dialog, which takes room for its scroll bars */
  public static void placeNear(JDialog dialog, Component owner, JScrollPane scrollPane) {
    GraphicsConfiguration screen = owner.getGraphicsConfiguration() != null
      ? owner.getGraphicsConfiguration()
      : GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
    Insets taskBarAndSuch = Toolkit.getDefaultToolkit().getScreenInsets(screen);
    Rectangle usable = screen.getBounds();
    usable.x += taskBarAndSuch.left;
    usable.y += taskBarAndSuch.top;
    usable.width -= taskBarAndSuch.left + taskBarAndSuch.right;
    usable.height -= taskBarAndSuch.top + taskBarAndSuch.bottom;
    dialog.setBounds(of(withRoomForScrollBars(dialog.getSize(), usable, scrollPane),
      screenRectOfVisiblePart(owner, usable), usable));
  }

  /** The window is sized for the whole diagram. Where that is more than the screen has, the diagram scrolls, and the
   * scroll bar takes room from the other direction, which would make a second scroll bar necessary. */
  private static Dimension withRoomForScrollBars(Dimension wanted, Rectangle usable, JScrollPane scrollPane) {
    int width = wanted.width;
    int height = wanted.height;
    if (wanted.height > usable.height) {
      width += scrollPane.getVerticalScrollBar().getPreferredSize().width;
    }
    if (wanted.width > usable.width) {
      height += scrollPane.getHorizontalScrollBar().getPreferredSize().height;
    }
    return new Dimension(width, height);
  }

  private static Rectangle screenRectOfVisiblePart(Component owner, Rectangle fallback) {
    if (!owner.isShowing()) {
      return fallback;
    }
    Rectangle visible = owner instanceof JComponent ? ((JComponent) owner).getVisibleRect() : new Rectangle(owner.getSize());
    Point origin = owner.getLocationOnScreen();
    return new Rectangle(origin.x + visible.x, origin.y + visible.y, visible.width, visible.height);
  }

  private static int within(int wanted, int start, int room) {
    return Math.max(start, Math.min(wanted, start + room));
  }
}
