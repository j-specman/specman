package classman.diagram.common.render.shape;

import classman.diagram.common.render.AbstractSceneElement;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** What the boxes of a diagram form draw: their parts in the order they are drawn, and where they are. */
public class BoxLayerLayout {
    /** The parts of all boxes and of their change marks, the first one at the bottom. */
    public final List<AbstractSceneElement> elements;
    /** The laid out boxes in the order they are drawn. */
    public final List<ShapeLayout> boxes;
    /** The smallest rectangle around the frames of the boxes, null if there is no box. */
    public final Rectangle2D.Double covered;

    public BoxLayerLayout(List<AbstractSceneElement> elements, List<ShapeLayout> boxes, Rectangle2D.Double covered) {
        this.elements = List.copyOf(elements);
        this.boxes = List.copyOf(boxes);
        this.covered = covered;
    }
}
