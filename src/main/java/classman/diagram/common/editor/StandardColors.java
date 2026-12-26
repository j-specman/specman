package classman.diagram.common.editor;

import classman.diagram.common.render.DiagramStyle;
import classman.diagram.common.render.StereotypeLook;

/** The colors which an element has without a color of its own: what the style dialog shows for "default". An element
 * whose stereotype refers to a configuration of the host has the colors of the configuration where it has some. */
public final class StandardColors {
  public static final StandardColors NOTE = new StandardColors(DiagramStyle.NOTE_FILL, DiagramStyle.TEXT_COLOR,
    DiagramStyle.STROKE);
  public static final StandardColors RELATION = new StandardColors(null, DiagramStyle.TEXT_COLOR, DiagramStyle.STROKE);
  /** The pentagon of a fragment is white, its operands have no background. */
  public static final StandardColors FRAGMENT = new StandardColors(DiagramStyle.WHITE, DiagramStyle.TEXT_COLOR,
    DiagramStyle.STROKE);

  /** The background, null for an element without one. */
  public final String fill;
  public final String text;
  public final String line;

  private StandardColors(String fill, String text, String line) {
    this.fill = fill;
    this.text = text;
    this.line = line;
  }

  /** @param standardFill the background of the element without a stereotype
   * @param look what the host says about the configuration which the stereotype of the element refers to, null if the
   * element has no such stereotype */
  public static StandardColors forStereotype(String standardFill, StereotypeLook look) {
    if (look == null) {
      return new StandardColors(standardFill, DiagramStyle.TEXT_COLOR, DiagramStyle.STROKE);
    }
    return new StandardColors(
      look.background != null ? look.background : standardFill,
      look.foreground != null ? look.foreground : DiagramStyle.TEXT_COLOR,
      look.border != null ? look.border : DiagramStyle.STROKE);
  }
}
