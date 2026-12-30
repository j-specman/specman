package classman.diagram.common.editor;

import classman.diagram.common.render.SceneColor;

import javax.swing.Icon;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;

/** A small filled rectangle in a color, with a thin border, for buttons which show a color. A transparent color is
 * shown on white. */
public class ColorSwatchIcon implements Icon {
  private static final int WIDTH = 32;
  private static final int HEIGHT = 14;

  private final Color color;
  private final int width;
  private final int height;

  /** @param color a color like #f2e9c4, or #f2e9c480 if it is transparent */
  public ColorSwatchIcon(String color) {
    this(color, WIDTH, HEIGHT);
  }

  /** @param color a color like #f2e9c4, or #f2e9c480 if it is transparent */
  public ColorSwatchIcon(String color, int width, int height) {
    this.color = SceneColor.parse(color);
    this.width = width;
    this.height = height;
  }

  @Override
  public void paintIcon(Component component, Graphics g, int x, int y) {
    g.setColor(Color.WHITE);
    g.fillRect(x, y, width, height);
    g.setColor(color);
    g.fillRect(x, y, width, height);
    g.setColor(Color.GRAY);
    g.drawRect(x, y, width - 1, height - 1);
  }

  @Override
  public int getIconWidth() {
    return width;
  }

  @Override
  public int getIconHeight() {
    return height;
  }
}
