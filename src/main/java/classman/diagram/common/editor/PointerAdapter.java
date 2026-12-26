package classman.diagram.common.editor;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.function.Consumer;
import java.util.function.Function;

import static common.input.UiInputConventions.isGridSuspendedDown;
import static common.input.UiInputConventions.isMenuShortcutDown;
import static common.input.UiInputConventions.isPopupTrigger;
import static common.input.UiInputConventions.isPrimaryButton;
import static common.input.UiInputConventions.isScalingFromCenterDown;

/** Turns the mouse events of the left button into the calls of a {@link PointerListener}, in points of the diagram,
 * and a click which opens the context menu into a request for it.
 * A drag only starts when the mouse has moved a few pixels, so that a click which shakes a little is no drag. */
class PointerAdapter extends MouseAdapter {
  private static final int DRAG_THRESHOLD = 3;

  private final Function<Point, Point2D> toDiagram;
  private final Consumer<Point> scrollTo;
  private PointerListener listener;
  private Point pressedAt;
  private Point lastAt;
  private boolean dragging;
  private Cursor cursorBeforeDrag;

  /** @param toDiagram maps a point of the canvas to the point of the diagram it shows
   * @param scrollTo makes the point of the canvas visible, as a drag may go beyond the window */
  PointerAdapter(Function<Point, Point2D> toDiagram, Consumer<Point> scrollTo) {
    this.toDiagram = toDiagram;
    this.scrollTo = scrollTo;
  }

  void setListener(PointerListener listener) {
    this.listener = listener;
  }

  /** Gives the component the cursor which the listener wants at the place where the mouse was last seen. While the
   * mouse is dragged the cursor stays as it is. */
  void updateCursor(Component component) {
    if (listener != null && lastAt != null && !dragging) {
      component.setCursor(listener.cursorAt(toDiagram.apply(lastAt)));
    }
  }

  @Override
  public void mouseMoved(MouseEvent e) {
    lastAt = e.getPoint();
    if (listener != null) {
      listener.hovered(toDiagram.apply(lastAt));
    }
    updateCursor(e.getComponent());
  }

  @Override
  public void mousePressed(MouseEvent e) {
    if (listener == null) {
      return;
    }
    lastAt = e.getPoint();
    if (isPopupTrigger(e)) {
      requestContextMenu(e);
    }
    else if (isPrimaryButton(e)) {
      e.getComponent().requestFocusInWindow();
      boolean multiSelect = isMenuShortcutDown(e);
      if (e.getClickCount() > 1 && !multiSelect) {
        listener.doubleClicked(toDiagram.apply(e.getPoint()));
        return;
      }
      pressedAt = e.getPoint();
      dragging = false;
      listener.gridSuspended(isGridSuspendedDown(e));
      listener.scalesFromCenter(isScalingFromCenterDown(e));
      if (multiSelect) {
        listener.pressedWithCtrl(toDiagram.apply(pressedAt));
      }
      else {
        listener.pressed(toDiagram.apply(pressedAt));
      }
    }
  }

  /** The focus goes to the canvas first, so that a text which is typed is finished before the menu. */
  private void requestContextMenu(MouseEvent e) {
    e.getComponent().requestFocusInWindow();
    listener.contextMenuRequested(toDiagram.apply(e.getPoint()));
  }

  @Override
  public void mouseDragged(MouseEvent e) {
    if (pressedAt == null || (!dragging && pressedAt.distance(e.getPoint()) < DRAG_THRESHOLD)) {
      return;
    }
    dragging = true;
    lastAt = e.getPoint();
    scrollTo.accept(e.getPoint());
    listener.gridSuspended(isGridSuspendedDown(e));
    listener.scalesFromCenter(isScalingFromCenterDown(e));
    listener.dragged(toDiagram.apply(e.getPoint()), e.isShiftDown());
    showCursorWhileDragged(e.getComponent());
  }

  /** Shows the cursor which the listener wants for the point of the drag, and brings back the one of the start of the drag
   * when it wants none. */
  private void showCursorWhileDragged(Component component) {
    Cursor wanted = listener.cursorWhileDragged(toDiagram.apply(lastAt));
    if (wanted != null) {
      if (cursorBeforeDrag == null) {
        cursorBeforeDrag = component.getCursor();
      }
      component.setCursor(wanted);
    }
    else if (cursorBeforeDrag != null) {
      component.setCursor(cursorBeforeDrag);
      cursorBeforeDrag = null;
    }
  }

  @Override
  public void mouseReleased(MouseEvent e) {
    if (listener != null && isPopupTrigger(e)) {
      requestContextMenu(e);
      return;
    }
    if (pressedAt == null) {
      return;
    }
    pressedAt = null;
    dragging = false;
    cursorBeforeDrag = null;
    lastAt = e.getPoint();
    listener.gridSuspended(isGridSuspendedDown(e));
    listener.scalesFromCenter(isScalingFromCenterDown(e));
    listener.released(toDiagram.apply(e.getPoint()));
    updateCursor(e.getComponent());
  }
}
