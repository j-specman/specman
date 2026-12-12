package classman.sketchdiagram.editor;

import classman.common.model.v001.ElementStyleModel_V001;

/** What the user chose in the style dialog of shapes: the style, and bold and italic, where null means that the user
 * left it alone, so shapes which differ in it keep what they have. */
final class SketchStyleChoice {
    final ElementStyleModel_V001 style;
    final Boolean bold;
    final Boolean italic;

    SketchStyleChoice(ElementStyleModel_V001 style, Boolean bold, Boolean italic) {
        this.style = style;
        this.bold = bold;
        this.italic = italic;
    }
}
