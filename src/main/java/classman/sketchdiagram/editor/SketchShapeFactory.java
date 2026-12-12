package classman.sketchdiagram.editor;

import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.sketchdiagram.model.v001.Arrowhead_V001;
import classman.sketchdiagram.model.v001.BoxModel_V001;
import classman.sketchdiagram.model.v001.EllipseModel_V001;
import classman.sketchdiagram.model.v001.LineEndModel_V001;
import classman.sketchdiagram.model.v001.LineModel_V001;
import classman.sketchdiagram.model.v001.TextFieldModel_V001;

/** Makes the shapes which the palette offers. */
final class SketchShapeFactory {
    static final int DEFAULT_WIDTH = 100;
    static final int DEFAULT_HEIGHT = 60;
    static final int TEXT_FIELD_WIDTH = 160;

    BoxModel_V001 box(int x, int y, String id) {
        return sized(new BoxModel_V001(x, y, DEFAULT_WIDTH), id);
    }

    EllipseModel_V001 ellipse(int x, int y, String id) {
        return sized(new EllipseModel_V001(x, y, DEFAULT_WIDTH), id);
    }

    /** @return a line from the point to the same point, whose end is dragged away to give it its length */
    LineModel_V001 line(int x, int y, Arrowhead_V001 endArrowhead, String id) {
        LineModel_V001 line = new LineModel_V001(LineEndModel_V001.free(x, y), LineEndModel_V001.free(x, y));
        line.endArrowhead = endArrowhead;
        line.id = id;
        return line;
    }

    /** @return a text field with a width and no height: it is as high as its text */
    TextFieldModel_V001 textField(int x, int y, String id) {
        TextFieldModel_V001 field = new TextFieldModel_V001(x, y, TEXT_FIELD_WIDTH);
        field.id = id;
        return field;
    }

    private <S extends AbstractShapeModel_V001> S sized(S shape, String id) {
        shape.height = DEFAULT_HEIGHT;
        shape.id = id;
        return shape;
    }
}
