package classman.diagram.common.render;

import javax.swing.Icon;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** A vector graphic as a Swing icon of a square size. It is painted as vectors on each repaint, so it stays sharp at any
 * size and on any display scaling. */
public final class VectorImageIcon implements Icon {
  private final VectorImage image;
  private final int size;

  public VectorImageIcon(VectorImage image, int size) {
    this.image = image;
    this.size = size;
  }

  @Override
  public void paintIcon(Component c, Graphics g, int x, int y) {
    Graphics2D g2 = (Graphics2D) g.create();
    try {
      image.paint(g2, x, y, size, size);
    }
    finally {
      g2.dispose();
    }
  }

  @Override
  public int getIconWidth() {
    return size;
  }

  @Override
  public int getIconHeight() {
    return size;
  }
}
