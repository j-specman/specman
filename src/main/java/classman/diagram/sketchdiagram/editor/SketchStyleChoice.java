package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;

/** What the user chose in the style dialog of shapes: the style, bold and italic, where null means that the user left
 * it alone, so shapes which differ in it keep what they have, and the width and the pattern of the outline. */
final class SketchStyleChoice {
    final ElementStyleModel_V001 style;
    final Boolean bold;
    final Boolean italic;
    final OutlineChoice outline;

    SketchStyleChoice(ElementStyleModel_V001 style, Boolean bold, Boolean italic, OutlineChoice outline) {
        this.style = style;
        this.bold = bold;
        this.italic = italic;
        this.outline = outline;
    }
}
