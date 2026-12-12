package classman.sketchdiagram.editor;

import classman.common.editor.EditorTexts;
import classman.common.editor.ElementStyleDialog;
import classman.common.editor.StandardColors;
import classman.common.model.v001.ElementStyleModel_V001;
import classman.sketchdiagram.model.v001.AbstractOutlinedShapeModel_V001;
import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.sketchdiagram.render.SketchDiagramRenderer;
import classman.sketchdiagram.render.SketchDiagramStyle;

import javax.swing.SwingUtilities;
import java.awt.Component;
import java.util.List;

/** The style dialog of the sketch diagram: the shared dialog with what is specific for shapes, its parts, its standard
 * colors and its preview. */
final class SketchStyleDialogs {
    private SketchStyleDialogs() {
    }

    /** @return the dialog for the selected shapes, which offers the parts of the style which all of them have, and shows
     * the first one as the preview */
    static ElementStyleDialog forShapes(Component parent, ShapeFormatting formatting, ElementStyleModel_V001 start,
                                        SketchDiagramRenderer renderer, List<String> changeSets, EditorTexts texts) {
        AbstractShapeModel_V001 first = formatting.first();
        String standardFill = first instanceof AbstractOutlinedShapeModel_V001 ? SketchDiagramStyle.SHAPE_FILL : null;
        return new ElementStyleDialog(SwingUtilities.getWindowAncestor(parent), start, renderer.changePalette(),
            changeSets, texts, "style.dialog.title.shape", formatting.commonStyleProperties(),
            StandardColors.forStereotype(standardFill, null),
            (style, changeSet) -> SketchShapePreview.scene(renderer, first, style, changeSet));
    }
}
