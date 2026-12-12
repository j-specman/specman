package classman.sketchdiagram.editor;

import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.sketchdiagram.model.v001.BoxModel_V001;
import classman.sketchdiagram.model.v001.EllipseModel_V001;

/** Makes the shapes which the palette offers. */
final class SketchShapeFactory {
    static final int DEFAULT_WIDTH = 100;
    static final int DEFAULT_HEIGHT = 60;

    BoxModel_V001 box(int x, int y, String id) {
        return sized(new BoxModel_V001(x, y, DEFAULT_WIDTH), id);
    }

    EllipseModel_V001 ellipse(int x, int y, String id) {
        return sized(new EllipseModel_V001(x, y, DEFAULT_WIDTH), id);
    }

    private <S extends AbstractShapeModel_V001> S sized(S shape, String id) {
        shape.height = DEFAULT_HEIGHT;
        shape.id = id;
        return shape;
    }
}
