package classman.diagram.common.editor;

import java.awt.Cursor;
import java.awt.geom.Point2D;

/** What the mouse does on the canvas, in points of the diagram. */
public interface PointerListener {
  void pressed(Point2D at);

  /** Called before every press, drag and release, with whether the user holds the key which switches the grid off for
   * what is placed or dragged. A listener which has a use for it overrides this method. */
  default void gridSuspended(boolean isSuspended) {
  }

  /** Called before every press, drag and release, with whether the user holds the key which makes a size handle scale
   * around the center. A listener which has a use for it overrides this method. */
  default void scalesFromCenter(boolean isFromCenter) {
  }

  /** Called instead of {@link #pressed} when the user holds Ctrl: the press adds to the selection. */
  void pressedWithCtrl(Point2D at);

  /** Only called after the mouse has moved a little away from where it was pressed. */
  void dragged(Point2D at);

  /** Called by the canvas instead of {@link #dragged(Point2D)}, with the state of the Shift key. A listener which has a use
   * for it overrides this method. */
  default void dragged(Point2D at, boolean isShiftDown) {
    dragged(at);
  }

  void released(Point2D at);

  /** Called instead of {@link #pressed} for the second press of a double click. */
  void doubleClicked(Point2D at);

  /** Called when the user asks for the context menu, with the right mouse button or the key of the keyboard which
   * does the same. */
  void contextMenuRequested(Point2D at);

  /** @return the cursor which the mouse has at the point, when it is moved without a button pressed */
  Cursor cursorAt(Point2D at);

  /** Called when the mouse is moved without a button pressed, with the point of the diagram it is at. */
  default void hovered(Point2D at) {
  }

  /** @return the cursor which replaces the one the mouse had when the drag started, while the mouse is dragged to the
   * point, null if that stays */
  default Cursor cursorWhileDragged(Point2D at) {
    return null;
  }
}
