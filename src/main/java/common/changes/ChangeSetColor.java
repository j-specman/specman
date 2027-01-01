package common.changes;

import java.awt.Color;

/** The color of one change set: its name, the color of its marks, and the color of the frame around a selected diagram
 * element which it has marked, if the usual selection color can't be told from its own. */
public class ChangeSetColor {
  private static final float DOT_SATURATION = 0.8f;

  private final String name;
  private final Color color;
  private final Color selectColor;

  ChangeSetColor(String name, Color color, Color selectColor) {
    this.name = name;
    this.color = color;
    this.selectColor = selectColor;
  }

  public String name() {
    return name;
  }

  public Color color() {
    return color;
  }

  /** @return the color with its saturation raised to {@value #DOT_SATURATION}: where the color is shown in a very small
   * area, like a dot in a menu, it stays visible, also if the color of the change set is pale */
  public Color saturatedColor() {
    return saturate(color);
  }

  /** @return the color with the saturation of {@link #saturatedColor()} */
  public static Color saturate(Color color) {
    float[] hsb = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
    hsb[1] = DOT_SATURATION;
    return Color.getHSBColor(hsb[0], hsb[1], hsb[2]);
  }

  /** @return null if the usual selection color can be told from the color of this change set */
  public Color selectColor() {
    return selectColor;
  }
}
