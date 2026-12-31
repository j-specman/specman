package common.changes;

import javax.swing.Icon;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** A small dot in the color of a change set, for the buttons and menus which choose the change set. */
public class DotIcon implements Icon {
  private static final int SIZE = 10;
  private final Color color;

  public DotIcon(Color color) {
    this.color = color;
  }

  @Override
  public void paintIcon(Component c, Graphics g, int x, int y) {
    Graphics2D g2 = (Graphics2D) g.create();
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2.setColor(color);
    g2.fillOval(x, y, SIZE, SIZE);
    g2.setColor(color.darker());
    g2.drawOval(x, y, SIZE, SIZE);
    g2.dispose();
  }

  @Override
  public int getIconWidth() {
    return SIZE;
  }

  @Override
  public int getIconHeight() {
    return SIZE;
  }
}
