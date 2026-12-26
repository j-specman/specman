package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.InlineTextField;
import classman.diagram.common.editor.InlineTextSpec;
import classman.diagram.common.render.SceneColor;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.HorizontalAlign_V001;
import classman.diagram.sketchdiagram.model.v001.TextAlignModel_V001;
import classman.diagram.sketchdiagram.render.ShapeLayout;
import classman.diagram.sketchdiagram.render.SketchShapeLayouter;

import java.awt.Color;
import java.awt.geom.Rectangle2D;

/** Tells the text field where the text of a shape is and how it looks, so that the field lies over it. The field is as
 * wide as the text area plus what the text inside a field is away from its edge, so it wraps where the diagram does. */
final class ShapeTextSpecs {
    private static final int OPAQUE = 255;

    private ShapeTextSpecs() {
    }

    static InlineTextSpec of(ShapeLayout layout) {
        AbstractShapeModel_V001 shape = layout.shape;
        TextAlignModel_V001 align = SketchShapeLayouter.alignOf(shape);
        Rectangle2D.Double block = layout.textBlock;
        Rectangle2D box = new Rectangle2D.Double(block.x - InlineTextField.SIDE_INSET, block.y,
            block.width + 2 * InlineTextField.SIDE_INSET, block.height);
        InlineTextSpec spec = new InlineTextSpec(shape.text == null ? "" : shape.text, block, box,
            SketchShapeLayouter.fontOf(shape), shape.bold, align.horizontal == HorizontalAlign_V001.CENTER,
            align.horizontal == HorizontalAlign_V001.RIGHT, false, true, false, false, 0, "", "", null);
        boolean hasOwnColors = shape.style.fill != null || shape.style.textColor != null;
        return hasOwnColors ? spec.withColors(opaqueOnWhite(shape.style.textColor), opaqueOnWhite(shape.style.fill)) : spec;
    }

    /** @return the color as it looks on white, so that a color which is not opaque can be the background of a field;
     * null for no color */
    private static Color opaqueOnWhite(String color) {
        if (color == null) {
            return null;
        }
        Color parsed = SceneColor.parse(color);
        double share = parsed.getAlpha() / (double) OPAQUE;
        return new Color(mixWithWhite(parsed.getRed(), share), mixWithWhite(parsed.getGreen(), share),
            mixWithWhite(parsed.getBlue(), share));
    }

    private static int mixWithWhite(int channel, double share) {
        return (int) Math.round(channel * share + OPAQUE * (1 - share));
    }
}
