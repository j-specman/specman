package common.graphics;

import com.formdev.flatlaf.extras.FlatSVGIcon;

import javax.swing.UIManager;
import java.awt.Color;

/** Reads the SVG icons of the toolbars and menus of Specman and Classman. */
public final class SvgIcons {
  private SvgIcons() {}

  /**
   * Loads an SVG classpath resource as vector icon. Pure black is mapped to the current label foreground
   * color, so the icon follows the look-and-feel; all other colors stay untouched.
   */
  public static FlatSVGIcon read(String svgPath, int size) {
    if (SvgIcons.class.getClassLoader().getResource(svgPath) == null) {
      throw new IllegalArgumentException("Can't load svg icon " + svgPath);
    }
    FlatSVGIcon icon = new FlatSVGIcon(svgPath, size, size, SvgIcons.class.getClassLoader());
    icon.setColorFilter(new FlatSVGIcon.ColorFilter(
        color -> Color.BLACK.equals(color) ? UIManager.getColor("Label.foreground") : color));
    return icon;
  }
}
