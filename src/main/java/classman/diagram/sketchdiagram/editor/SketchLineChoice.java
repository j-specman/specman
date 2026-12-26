package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;

/** What the user chose in the style dialog of lines: the style and the look of the line, where the parts which the user
 * left alone are null or not chosen, so lines which differ in them keep what they have. */
final class SketchLineChoice {
    final ElementStyleModel_V001 style;
    final LineLookChoice look;

    SketchLineChoice(ElementStyleModel_V001 style, LineLookChoice look) {
        this.style = style;
        this.look = look;
    }
}
