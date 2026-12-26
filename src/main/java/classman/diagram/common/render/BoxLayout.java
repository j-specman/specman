package classman.diagram.common.render;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** A box of a diagram which is laid out: its size, and its parts relative to its top left corner. */
public class BoxLayout {
    public final double width;
    public final double height;
    /** How far the parts of the box, like the frame of an added class, reach out of it on every side. */
    public final double outset;
    private final List<AbstractSceneElement> elements;

    /** @param outset how far the parts reach out of the box */
    public BoxLayout(double width, double height, List<AbstractSceneElement> elements, double outset) {
        this.width = width;
        this.height = height;
        this.outset = outset;
        this.elements = List.copyOf(elements);
    }

    /** The parts of the box, moved so that its top left corner is at the given point. */
    public List<AbstractSceneElement> placedAt(double x, double y) {
        return elements.stream().map(element -> element.translated(x, y)).toList();
    }

    /** The area of the box at the given point including the parts which reach out of it. */
    public Rectangle2D.Double coveredAt(double x, double y) {
        return new Rectangle2D.Double(x - outset, y - outset, width + 2 * outset, height + 2 * outset);
    }
}
