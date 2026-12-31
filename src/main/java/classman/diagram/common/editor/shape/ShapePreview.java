package classman.diagram.common.editor.shape;

import classman.diagram.common.editor.StylePreview;
import classman.diagram.common.model.v001.shape.AbstractOutlinedShapeModel_V001;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.EllipseModel_V001;
import classman.diagram.common.model.v001.shape.TextFieldModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

/** The shape which the style dialog of shapes shows: one shape of the kind of the first selected one, with a short
 * text, its bold, italic and alignment, in the style. With a change set a part of its text is marked. */
public final class ShapePreview {
    private static final int WIDTH = 160;
    private static final int HEIGHT = 70;

    private ShapePreview() {
    }

    /** @param template the shape whose kind and look of the text the preview has
     * @param outline what the user chose for the outline, which the preview shows if the template has one
     * @param changeSet the change set which marks the text, null for no mark
     * @param bold whether the text of the preview is bold, as the dialog has it now */
    public static AbstractShapeModel_V001 shapeFor(AbstractShapeModel_V001 template, ElementStyleModel_V001 style,
                                                   String changeSet, boolean bold, boolean italic,
                                                   OutlineChoice outline) {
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
        return shape;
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
