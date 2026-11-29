package classman.sequence.render;

import classman.render.AbstractSceneElement;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** A laid out message: what is drawn for it, the y of its arrow, and the area it covers. */
final class MessageLayout {
    final List<AbstractSceneElement> elements;
    final double arrowY;
    final Rectangle2D.Double bounds;

    MessageLayout(List<AbstractSceneElement> elements, double arrowY, Rectangle2D.Double bounds) {
        this.elements = elements;
        this.arrowY = arrowY;
        this.bounds = bounds;
    }
}
