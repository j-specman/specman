package classman.sketchdiagram.render;

import classman.common.render.AbstractSceneElement;
import classman.sketchdiagram.model.v001.LineModel_V001;

import java.awt.geom.Point2D;
import java.util.List;

/** A laid out line: what is drawn for it, and the points it runs over, for whoever has to find it with the mouse. */
public class LineLayout {
    public final LineModel_V001 line;
    /** The start, the waypoints and the end, with the glued ends resolved to points of the borders of their shapes. */
    public final List<Point2D.Double> path;
    public final List<AbstractSceneElement> elements;

    public LineLayout(LineModel_V001 line, List<Point2D.Double> path, List<AbstractSceneElement> elements) {
        this.line = line;
        this.path = List.copyOf(path);
        this.elements = List.copyOf(elements);
    }
}
