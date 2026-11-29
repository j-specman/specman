package classman.sequencediagram.render;

import classman.classdiagram.render.AbstractSceneElement;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** A laid out message: what is drawn for it, the y of its arrow, and the area it covers. */
final class MessageLayout {
    final List<AbstractSceneElement> elements;
    final double arrowY;
    final Rectangle2D.Double bounds;
    /** The area of the text, or where it would stand if the message has none. */
    final Rectangle2D.Double textArea;

    MessageLayout(List<AbstractSceneElement> elements, double arrowY, Rectangle2D.Double bounds,
                  Rectangle2D.Double textArea) {
        this.elements = elements;
        this.arrowY = arrowY;
        this.bounds = bounds;
        this.textArea = textArea;
    }
}
