package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.StylePreview;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;
import classman.diagram.common.render.Scene;
import classman.diagram.sketchdiagram.model.v001.AbstractOutlinedShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.BoxModel_V001;
import classman.diagram.sketchdiagram.model.v001.EllipseModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.TextFieldModel_V001;
import classman.diagram.sketchdiagram.render.SketchDiagramRenderer;

/** The diagram which the style dialog of shapes shows: one shape of the kind of the first selected one, with a short
 * text, its bold, italic and alignment, in the style. With a change set a part of its text is marked. */
final class SketchShapePreview {
    private static final int WIDTH = 160;
    private static final int HEIGHT = 70;

    private SketchShapePreview() {
    }

    /** @param template the shape whose kind and look of the text the preview has
     * @param outline what the user chose for the outline, which the preview shows if the template has one
     * @param changeSet the change set which marks the text, null for no mark
     * @param bold whether the text of the preview is bold, as the dialog has it now */
    static Scene scene(SketchDiagramRenderer renderer, AbstractShapeModel_V001 template, ElementStyleModel_V001 style,
                       String changeSet, boolean bold, boolean italic, OutlineChoice outline) {
        AbstractShapeModel_V001 shape = shapeLike(template);
        if (template instanceof AbstractOutlinedShapeModel_V001 outlined) {
            ((AbstractOutlinedShapeModel_V001) shape).outline = outline.appliedTo(outlined.outline);
        }
        shape.style = style.copy();
        shape.text = StylePreview.NOTE_TEXT;
        shape.bold = bold;
        shape.italic = italic;
        shape.align = template.align;
        if (changeSet != null) {
            shape.textChange = new TextChangeModel_V001(changeSet, StylePreview.NOTE_TEXT_BEFORE);
        }
        SketchDiagramModel_V001 diagram = new SketchDiagramModel_V001(null);
        diagram.elements.add(shape);
        return renderer.laidOut(diagram).scene;
    }

    private static AbstractShapeModel_V001 shapeLike(AbstractShapeModel_V001 template) {
        if (template instanceof BoxModel_V001 box) {
            BoxModel_V001 preview = new BoxModel_V001(0, 0, WIDTH);
            preview.radius = box.radius;
            preview.height = HEIGHT;
            return preview;
        }
        if (template instanceof EllipseModel_V001) {
            EllipseModel_V001 preview = new EllipseModel_V001(0, 0, WIDTH);
            preview.height = HEIGHT;
            return preview;
        }
        return new TextFieldModel_V001(0, 0, WIDTH);
    }
}
