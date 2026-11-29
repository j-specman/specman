package classman.classdiagram.editor;

import com.formdev.flatlaf.extras.FlatSVGIcon;

import javax.swing.Icon;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** The icons of the editor. Pure black in an icon is drawn in the text color of the look-and-feel. */
public final class EditorIcons {
  static final int SIZE = 28;
  static final int TOGGLE_SIZE = 24;

  static final String CLASS = "classman/classdiagram/editor/icons/class.svg";
  static final String INTERFACE = "classman/classdiagram/editor/icons/interface.svg";
  static final String ENUM = "classman/classdiagram/editor/icons/enum.svg";
  static final String NOTE = "classman/classdiagram/editor/icons/note.svg";
  static final String NAVIGABLE = "classman/classdiagram/editor/icons/navigable.svg";
  static final String ASSOCIATION = "classman/classdiagram/editor/icons/association.svg";
  static final String AGGREGATION = "classman/classdiagram/editor/icons/aggregation.svg";
  static final String COMPOSITION = "classman/classdiagram/editor/icons/composition.svg";
  static final String EXTENDS = "classman/classdiagram/editor/icons/extends.svg";
  static final String IMPLEMENTS = "classman/classdiagram/editor/icons/implements.svg";
  static final String ANCHOR = "classman/classdiagram/editor/icons/anchor.svg";
  static final String ASSOC_CLASS = "classman/classdiagram/editor/icons/assocclass.svg";
  static final String DEPENDENCY = "classman/classdiagram/editor/icons/dependency.svg";
  static final String FORMAT_PAINTER = "images/svg/material/format_paint.svg";
  static final String ZOOM_IN = "images/svg/material/zoom_in.svg";
  static final String ZOOM_OUT = "images/svg/material/zoom_out.svg";
  static final String COPY = "images/svg/material/content_copy.svg";
  static final String EXPORT = "images/svg/specman/file-export.svg";
  static final String HIDE_TEXT = "images/svg/material/left_panel_close.svg";
  static final String SHOW_TEXT = "images/svg/material/left_panel_open.svg";
  static final String LOGO = "images/svg/specman/classman-colored.svg";
  /** The sizes of the logo for the title bar, the task bar and the window switcher, which pick what fits their size. */
  static final int[] LOGO_SIZES = {16, 24, 32, 48, 64, 128};

  private EditorIcons() {}

  /** @return the logo of Classman in all sizes of {@link #LOGO_SIZES}, for the icons of a window */
  public static List<Image> logoImages() {
    List<Image> images = new ArrayList<>();
    for (int size : LOGO_SIZES) {
      Icon logo = read(LOGO, size);
      BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = image.createGraphics();
      try {
        logo.paintIcon(null, g, 0, 0);
      }
      finally {
        g.dispose();
      }
      images.add(image);
    }
    return images;
  }

  static FlatSVGIcon read(String path, int size) {
    if (EditorIcons.class.getClassLoader().getResource(path) == null) {
      throw new IllegalArgumentException("Can't load svg icon " + path);
    }
    FlatSVGIcon icon = new FlatSVGIcon(path, size, size, EditorIcons.class.getClassLoader());
    icon.setColorFilter(new FlatSVGIcon.ColorFilter(
      color -> Color.BLACK.equals(color) ? UIManager.getColor("Label.foreground") : color));
    return icon;
  }
}
