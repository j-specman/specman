package classman.diagram.common.editor;

import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.Color;
import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static common.input.UiInputConventions.isPrimaryButton;

/** Makes a palette button, or any other component, a drag source: while the mouse is dragged, a small window with the icon and label of the
 * button follows it, and where the mouse is released, the screen point is reported. A click without a drag creates
 * nothing. */
public class PaletteDragAdapter extends MouseAdapter {
  private static final int DRAG_THRESHOLD = 6;
  private static final int GHOST_OFFSET = 8;
  private static final int GHOST_PADDING_RIGHT = 5;

  private final Supplier<String> label;
  private final Supplier<Icon> icon;
  private final Consumer<Point> dropped;
  private final Runnable pressed;
  private Consumer<Point> moved = screenPoint -> { };
  private Point pressedAt;
  private JWindow ghost;

  /** @param label the text of the ghost, asked when the drag starts, since a button with variants changes it
   * @param icon the icon of the ghost, asked when the drag starts
   * @param pressed is run when the mouse is pressed on the button, whether a drag follows or not */
  public PaletteDragAdapter(Supplier<String> label, Supplier<Icon> icon, Consumer<Point> dropped, Runnable pressed) {
    this.label = label;
    this.icon = icon;
    this.dropped = dropped;
    this.pressed = pressed;
  }

  /** @param moved is run with the screen point each time the mouse is dragged while the ghost follows it, so that the
   * place where it would be dropped can be shown */
  public void whenMoved(Consumer<Point> moved) {
    this.moved = moved;
  }

  /** @return whether the mouse has been dragged far enough since it was pressed for the ghost to follow it */
  public boolean isDragging() {
    return ghost != null;
  }

  /** Ends a drag without a drop: the ghost goes, and nothing is reported when the mouse is released. */
  public void cancel() {
    pressedAt = null;
    if (ghost != null) {
      ghost.dispose();
      ghost = null;
    }
  }

  @Override
  public void mousePressed(MouseEvent e) {
    pressedAt = null;
    if (!isPrimaryButton(e)) {
      return;
    }
    pressedAt = e.getLocationOnScreen();
    pressed.run();
  }

  @Override
  public void mouseDragged(MouseEvent e) {
    if (pressedAt == null) {
      return;
    }
    Point at = e.getLocationOnScreen();
    if (ghost == null && pressedAt.distance(at) < DRAG_THRESHOLD) {
      return;
    }
    if (ghost == null) {
      ghost = newGhost(e.getComponent());
    }
    ghost.setLocation(at.x + GHOST_OFFSET, at.y + GHOST_OFFSET);
    ghost.setVisible(true);
    moved.accept(at);
  }

  @Override
  public void mouseReleased(MouseEvent e) {
    pressedAt = null;
    if (ghost == null) {
      return;
    }
    ghost.dispose();
    ghost = null;
    dropped.accept(e.getLocationOnScreen());
  }

  private JWindow newGhost(Component source) {
    JWindow window = new JWindow(SwingUtilities.getWindowAncestor(source));
    JLabel content = new JLabel(label.get(), icon.get(), JLabel.LEADING);
    content.setOpaque(true);
    content.setBackground(UIManager.getColor("Panel.background"));
    content.setBorder(new CompoundBorder(new LineBorder(Color.GRAY), new EmptyBorder(0, 0, 0, GHOST_PADDING_RIGHT)));
    window.setFocusableWindowState(false);
    window.add(content);
    window.pack();
    return window;
  }
}
