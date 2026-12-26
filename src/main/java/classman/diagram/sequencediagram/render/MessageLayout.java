package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** A laid out message: what is drawn for it, its line, the course of its arrow, and the area it covers. */
final class MessageLayout {
    final List<AbstractSceneElement> elements;
    /** The line of the arrow, which is one of the elements. */
    final AbstractSceneElement line;
    /** The arrowhead, and the dot of a lost or found message, which are among the elements. */
    final List<AbstractSceneElement> marks;
    /** The points of the arrow from its start to its end: two for a straight arrow, four for the loop of a self message. */
    final List<Point2D.Double> path;
    final Rectangle2D.Double bounds;
    /** The area of the text, or where it would stand if the message has none. */
    final Rectangle2D.Double textArea;

    MessageLayout(List<AbstractSceneElement> elements, AbstractSceneElement line, List<AbstractSceneElement> marks,
                  List<Point2D.Double> path, Rectangle2D.Double bounds, Rectangle2D.Double textArea) {
        this.elements = elements;
        this.line = line;
        this.marks = marks;
        this.path = List.copyOf(path);
        this.bounds = bounds;
        this.textArea = textArea;
    }

    /** @return the y where the arrow starts */
    double arrowY() {
        return path.get(0).y;
    }

    /** @return the y where the arrow ends, which differs from {@link #arrowY} for a self message only */
    double arrivalY() {
        return path.get(path.size() - 1).y;
    }
}
