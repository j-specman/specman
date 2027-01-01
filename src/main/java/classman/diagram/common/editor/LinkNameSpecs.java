package classman.diagram.common.editor;

import classman.diagram.common.render.DiagramStyle;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.TextFont;

import java.awt.Color;
import java.awt.geom.Rectangle2D;

/** Tells the text field for the name of a link where the name is and how it looks, so that the field lies over it. */
public final class LinkNameSpecs {
  private static final int MIN_FIELD_WIDTH = 60;

  private LinkNameSpecs() {
  }

  /** @param trackedColor the pale color of the change set which tracks changes, null if changes are not tracked */
  public static InlineTextSpec of(LinkArea area, Color trackedColor) {
    Rectangle2D name = area.hull.get(1);
    double margin = DiagramStyle.LINK_HULL_MARGIN;
    Rectangle2D text = new Rectangle2D.Double(name.getX() + margin, name.getY() + margin,
      name.getWidth() - 2 * margin, name.getHeight() - 2 * margin);
    return new InlineTextSpec(area.link.displayName(), text, null, TextFont.DEFAULT, false, true, false, false, false,
      true, MIN_FIELD_WIDTH, "", "", trackedColor);
  }
}
