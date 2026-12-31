package classman.diagram.common.editor.shape;

import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.render.Scene;

/** Lays out the shape which the style dialog of shapes shows as its preview, in a diagram of the kind of the editor,
 * so that it looks as it does there. */
@FunctionalInterface
public interface ShapePreviewer {
    Scene sceneOf(AbstractShapeModel_V001 previewShape);
}
