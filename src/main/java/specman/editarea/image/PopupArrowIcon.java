package specman.editarea.image;

import javax.swing.Icon;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

/** The small downward triangle which tells that a button opens a menu. It has the color of the text of the button. */
public class PopupArrowIcon implements Icon {
  private static final int WIDTH = 9;
  private static final int HEIGHT = 5;

  @Override
  public void paintIcon(Component component, Graphics graphics, int x, int y) {
    Graphics2D g = (Graphics2D) graphics.create();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    Color disabled = UIManager.getColor("Button.disabledText");
    g.setColor(component.isEnabled() || disabled == null ? component.getForeground() : disabled);
    Path2D.Double triangle = new Path2D.Double();
    triangle.moveTo(x, y);
    triangle.lineTo(x + WIDTH, y);
    triangle.lineTo(x + WIDTH / 2.0, y + HEIGHT);
    triangle.closePath();
    g.fill(triangle);
    g.dispose();
  }

  @Override
  public int getIconWidth() { return WIDTH; }

  @Override
  public int getIconHeight() { return HEIGHT; }
}
