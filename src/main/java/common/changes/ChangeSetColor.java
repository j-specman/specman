package common.changes;

import java.awt.Color;

/** The color of one change set: its name, the color of its marks, and the color of the frame around a selected diagram
 * element which it has marked, if the usual selection color can't be told from its own. */
public class ChangeSetColor {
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

  /** @return null if the usual selection color can be told from the color of this change set */
  public Color selectColor() {
    return selectColor;
  }
}
