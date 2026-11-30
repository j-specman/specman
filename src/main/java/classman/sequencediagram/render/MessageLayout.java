package classman.sequencediagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.SceneLine;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** A laid out message: what is drawn for it, its line, the y of its arrow, and the area it covers. */
final class MessageLayout {
    final List<AbstractSceneElement> elements;
    /** The line of the arrow, which is one of the elements. */
    final SceneLine line;
    /** The arrowhead, and the dot of a lost or found message, which are among the elements. */
    final List<AbstractSceneElement> marks;
    final double arrowY;
    final Rectangle2D.Double bounds;
    /** The area of the text, or where it would stand if the message has none. */
    final Rectangle2D.Double textArea;

    MessageLayout(List<AbstractSceneElement> elements, SceneLine line, List<AbstractSceneElement> marks, double arrowY,
                  Rectangle2D.Double bounds, Rectangle2D.Double textArea) {
        this.elements = elements;
        this.line = line;
        this.marks = marks;
        this.arrowY = arrowY;
        this.bounds = bounds;
        this.textArea = textArea;
    }
}
