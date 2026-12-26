package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;
import classman.diagram.sketchdiagram.model.v001.BoxModel_V001;
import classman.diagram.sketchdiagram.model.v001.EllipseModel_V001;
import classman.diagram.sketchdiagram.model.v001.IconModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.TextFieldModel_V001;

/** Makes the shapes which the palette offers. */
final class SketchShapeFactory {
    static final int DEFAULT_WIDTH = 96;
    static final int DEFAULT_HEIGHT = 64;
    static final int TEXT_FIELD_WIDTH = 160;
    /** The width and height of a new icon. */
    static final int ICON_SIZE = 24;

    BoxModel_V001 box(int x, int y, String id) {
        return sized(new BoxModel_V001(x, y, DEFAULT_WIDTH), id);
    }

    EllipseModel_V001 ellipse(int x, int y, String id) {
        return sized(new EllipseModel_V001(x, y, DEFAULT_WIDTH), id);
    }

    /** @return a closed line of the kind in the size which a new one has, with the top left corner of the rectangle around
     * it at the point */
    LineModel_V001 closedLine(SketchShapeKind kind, int x, int y, String id) {
        LineModel_V001 line = new LineModel_V001(LineEndModel_V001.free(x, y), LineEndModel_V001.free(x, y));
        place(line, kind, x, y, kind.width(), kind.height());
        line.id = id;
        return line;
    }

    /** Sets the corners of the closed line to those of the kind, stretched to the size, with the top left corner of the
     * rectangle around them at the point. */
    void place(LineModel_V001 line, SketchShapeKind kind, int x, int y, int width, int height) {
        LineEndModel_V001 corner = LineEndModel_V001.free(scaledX(kind, 0, x, width), scaledY(kind, 0, y, height));
        line.start = corner;
        line.end = corner;
        line.waypoints.clear();
        for (int i = 1; i < kind.cornerCount(); i++) {
            line.waypoints.add(new PositionModel_V001(scaledX(kind, i, x, width), scaledY(kind, i, y, height)));
        }
    }

    private static int scaledX(SketchShapeKind kind, int index, int x, int width) {
        return x + (int) Math.round((double) kind.cornerX(index) * width / kind.width());
    }

    private static int scaledY(SketchShapeKind kind, int index, int y, int height) {
        return y + (int) Math.round((double) kind.cornerY(index) * height / kind.height());
    }

    /** @return a line from the point to the same point, whose end is dragged away to give it its length */
    LineModel_V001 line(int x, int y, Arrowhead_V001 endArrowhead, String id) {
        LineModel_V001 line = new LineModel_V001(LineEndModel_V001.free(x, y), LineEndModel_V001.free(x, y));
        line.endArrowhead = endArrowhead;
        line.id = id;
        return line;
    }

    /** @return an icon of the configuration of the host with the usual size */
    IconModel_V001 icon(int x, int y, String configName, String id) {
        IconModel_V001 icon = new IconModel_V001(x, y, ICON_SIZE, ICON_SIZE, configName);
        icon.id = id;
        return icon;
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
