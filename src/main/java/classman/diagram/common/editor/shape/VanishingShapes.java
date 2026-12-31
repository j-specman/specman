package classman.diagram.common.editor.shape;

import classman.diagram.common.model.v001.shape.AbstractOutlinedShapeModel_V001;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.TextFieldModel_V001;
import classman.diagram.common.render.SceneColor;

/** Shapes which are nothing but their text: a text field, and a box or an ellipse whose fill and line are transparent.
 * Without text nothing of them can be seen or found, so they go away when the user deletes the text. */
public final class VanishingShapes {
    private VanishingShapes() {
    }

    /** @return true if nothing of the shape is left to see when its text is empty */
    public static boolean vanishesWithoutText(AbstractShapeModel_V001 shape) {
        if (shape instanceof TextFieldModel_V001) {
            return true;
        }
        return shape instanceof AbstractOutlinedShapeModel_V001 && isTransparent(shape.style.fill)
            && isTransparent(shape.style.lineColor);
    }

    private static boolean isTransparent(String color) {
        return color != null && SceneColor.parse(color).getAlpha() == 0;
    }
}
