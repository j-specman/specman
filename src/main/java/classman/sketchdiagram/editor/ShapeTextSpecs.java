package classman.sketchdiagram.editor;

import classman.common.editor.InlineTextField;
import classman.common.editor.InlineTextSpec;
import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.sketchdiagram.model.v001.HorizontalAlign_V001;
import classman.sketchdiagram.model.v001.TextAlignModel_V001;
import classman.sketchdiagram.render.ShapeLayout;
import classman.sketchdiagram.render.SketchShapeLayouter;

import java.awt.geom.Rectangle2D;

/** Tells the text field where the text of a shape is and how it looks, so that the field lies over it. The field is as
 * wide as the text area plus what the text inside a field is away from its edge, so it wraps where the diagram does. */
final class ShapeTextSpecs {
    private ShapeTextSpecs() {
    }

    static InlineTextSpec of(ShapeLayout layout) {
        AbstractShapeModel_V001 shape = layout.shape;
        TextAlignModel_V001 align = SketchShapeLayouter.alignOf(shape);
        Rectangle2D.Double block = layout.textBlock;
        Rectangle2D box = new Rectangle2D.Double(block.x - InlineTextField.SIDE_INSET, block.y,
            block.width + 2 * InlineTextField.SIDE_INSET, block.height);
        return new InlineTextSpec(shape.text == null ? "" : shape.text, block, box, SketchShapeLayouter.fontOf(shape),
            shape.bold, align.horizontal == HorizontalAlign_V001.CENTER, align.horizontal == HorizontalAlign_V001.RIGHT,
            false, true, false, false, 0, "", "", null);
    }
}
