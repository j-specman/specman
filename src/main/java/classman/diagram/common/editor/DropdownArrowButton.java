package classman.diagram.common.editor;

import javax.swing.JToggleButton;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.util.List;

import static common.input.UiInputConventions.isPrimaryButton;

/** A button of the palette with a small arrow at its corner, which opens a menu. The arrow has room of its own at the
 * right of the button, a press there opens the menu and is nothing else, see {@link #openMenu()}. */
public abstract class DropdownArrowButton extends JToggleButton {
  private static final int ARROW_WIDTH = 7;
  private static final int ARROW_HEIGHT = 4;
  private static final int ARROW_ROOM = 12;
  private static final int ARROW_MARGIN = 4;

  /** Shows the menu which the arrow stands for. */
  protected abstract void openMenu();

  /** @return all texts which the button may show, so that it is as wide as it needs to be for the longest and doesn't
   * change its width when it shows another one */
  protected abstract List<String> possibleTexts();

  @Override
  public Dimension getPreferredSize() {
    Dimension size = super.getPreferredSize();
    if (getText() == null || isPreferredSizeSet()) {
      return size;
    }
    FontMetrics metrics = getFontMetrics(getFont());
    int widest = possibleTexts().stream().mapToInt(metrics::stringWidth).max().orElse(0);
    return new Dimension(size.width - metrics.stringWidth(getText()) + widest, size.height);
  }

  @Override
  public Insets getInsets() {
    Insets insets = super.getInsets();
    return new Insets(insets.top, insets.left, insets.bottom, insets.right + ARROW_ROOM);
  }

  @Override
  protected void processMouseEvent(MouseEvent e) {
    boolean isPress = e.getID() == MouseEvent.MOUSE_PRESSED || e.getID() == MouseEvent.MOUSE_RELEASED
      || e.getID() == MouseEvent.MOUSE_CLICKED;
    if (isPress && isPrimaryButton(e) && isInArrowZone(e.getPoint()) && !getModel().isPressed()) {
      if (e.getID() == MouseEvent.MOUSE_PRESSED && isEnabled()) {
        openMenu();
      }
      e.consume();
      return;
    }
    super.processMouseEvent(e);
  }

  private boolean isInArrowZone(Point at) {
    return at.x >= getWidth() - ARROW_ROOM - ARROW_MARGIN;
  }

  @Override
  protected void paintComponent(Graphics g) {
    super.paintComponent(g);
    Graphics2D g2 = (Graphics2D) g.create();
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    Color color = UIManager.getColor("Label.foreground");
    g2.setColor(color != null ? color : Color.BLACK);
    int right = getWidth() - ARROW_MARGIN;
    int bottom = getHeight() - ARROW_MARGIN;
    g2.fillPolygon(new int[] {right - ARROW_WIDTH, right, right - ARROW_WIDTH / 2},
      new int[] {bottom - ARROW_HEIGHT, bottom - ARROW_HEIGHT, bottom}, 3);
    g2.dispose();
  }
}
