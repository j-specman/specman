package classman.app.tree;

import javax.swing.Icon;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** An icon with a small colored dot in its lower right corner, which says that something is marked which the row
 * doesn't show itself. The dot has a white rim and a gray outline, so that it stands out of the icon whatever the icon
 * and the color look like. */
final class MarkedIcon implements Icon {
  private static final int DOT_SIZE = 8;
  private static final int RIM = 1;

  private final Icon icon;
  private final Color dotColor;

  MarkedIcon(Icon icon, Color dotColor) {
    this.icon = icon;
    this.dotColor = dotColor;
  }

  @Override
  public void paintIcon(Component component, Graphics g, int x, int y) {
    icon.paintIcon(component, g, x, y);
    Graphics2D g2 = (Graphics2D) g.create();
    try {
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      int dotX = x + icon.getIconWidth() - DOT_SIZE;
      int dotY = y + icon.getIconHeight() - DOT_SIZE;
      g2.setColor(Color.WHITE);
      g2.fillOval(dotX - RIM, dotY - RIM, DOT_SIZE + 2 * RIM, DOT_SIZE + 2 * RIM);
      g2.setColor(dotColor);
      g2.fillOval(dotX, dotY, DOT_SIZE, DOT_SIZE);
      g2.setColor(Color.GRAY);
      g2.drawOval(dotX, dotY, DOT_SIZE, DOT_SIZE);
    }
    finally {
      g2.dispose();
    }
  }

  @Override
  public int getIconWidth() {
    return icon.getIconWidth();
  }

  @Override
  public int getIconHeight() {
    return icon.getIconHeight();
  }
}
