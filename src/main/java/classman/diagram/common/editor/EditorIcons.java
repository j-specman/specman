package classman.diagram.common.editor;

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
  public static final int SIZE = 28;
  public static final int TOGGLE_SIZE = 24;

  public static final String FORMAT_PAINTER = "images/svg/material/format_paint.svg";
  public static final String ZOOM_IN = "images/svg/material/zoom_in.svg";
  public static final String ZOOM_OUT = "images/svg/material/zoom_out.svg";
  public static final String TRACK_CHANGES = "images/svg/material/format_ink_highlighter.svg";
  public static final String COPY = "images/svg/material/content_copy.svg";
  public static final String EXPORT = "images/svg/specman/file-export.svg";
  /** The icons which the editors of several kinds of diagram share. */
  public static final String NOTE = "classman/diagram/classdiagram/editor/icons/note.svg";
  public static final String BOX = "classman/diagram/sketchdiagram/editor/icons/box.svg";
  public static final String TEXT_FIELD = "classman/diagram/sketchdiagram/editor/icons/textfield.svg";
  public static final String ANCHOR = "classman/diagram/classdiagram/editor/icons/anchor.svg";
  public static final String HIDE_TEXT = "images/svg/material/left_panel_close.svg";
  public static final String SHOW_TEXT = "images/svg/material/left_panel_open.svg";
  public static final String LOGO = "images/svg/specman/classman-colored.svg";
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

  public static FlatSVGIcon read(String path, int size) {
    if (EditorIcons.class.getClassLoader().getResource(path) == null) {
      throw new IllegalArgumentException("Can't load svg icon " + path);
    }
    FlatSVGIcon icon = new FlatSVGIcon(path, size, size, EditorIcons.class.getClassLoader());
    icon.setColorFilter(new FlatSVGIcon.ColorFilter(
      color -> Color.BLACK.equals(color) ? UIManager.getColor("Label.foreground") : color));
    return icon;
  }
}
