package classman.diagram.common.editor.shape;

import classman.model.v001.shared.ElementStyleModel_V001;

/** What the user chose in the style dialog of shapes: the style, bold and italic, where null means that the user left
 * it alone, so shapes which differ in it keep what they have, and the width and the pattern of the outline. */
public final class ShapeStyleChoice {
    public final ElementStyleModel_V001 style;
    public final Boolean bold;
    public final Boolean italic;
    public final OutlineChoice outline;

    public ShapeStyleChoice(ElementStyleModel_V001 style, Boolean bold, Boolean italic, OutlineChoice outline) {
        this.style = style;
        this.bold = bold;
        this.italic = italic;
        this.outline = outline;
    }
}
