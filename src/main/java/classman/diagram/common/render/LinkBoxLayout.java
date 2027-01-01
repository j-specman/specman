package classman.diagram.common.render;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A link which is laid out: the box which it takes, and its parts relative to the top left corner of it. The mark of
 * a change is kept apart, because a sketch puts it on another level than the icon and the name. */
public class LinkBoxLayout extends BoxLayout {
    private final List<AbstractSceneElement> mark;
    private final List<AbstractSceneElement> drawn;
    private final List<Rectangle2D.Double> hull;

    /** @param mark the frame of an added or removed link, empty for any other
     * @param drawn the icon and the name, and what marks the name of a removed link
     * @param hull the rectangles of the icon and of the name, relative to the top left corner of the box: the shape
     * which an anchor line leaves, narrower than the box where the name is wider than the icon */
    public LinkBoxLayout(double width, double height, List<AbstractSceneElement> mark,
                         List<AbstractSceneElement> drawn, List<Rectangle2D.Double> hull, double outset) {
        super(width, height, concat(mark, drawn), outset);
        this.mark = List.copyOf(mark);
        this.drawn = List.copyOf(drawn);
        this.hull = List.copyOf(hull);
    }

    private static List<AbstractSceneElement> concat(List<AbstractSceneElement> first, List<AbstractSceneElement> second) {
        List<AbstractSceneElement> all = new ArrayList<>(first);
        all.addAll(second);
        return all;
    }

    /** The mark of the change, moved so that the top left corner of the link is at the given point. */
    public List<AbstractSceneElement> markAt(double x, double y) {
        return mark.stream().map(element -> element.translated(x, y)).toList();
    }

    /** The icon and the name, moved so that the top left corner of the link is at the given point. */
    public List<AbstractSceneElement> drawnAt(double x, double y) {
        return drawn.stream().map(element -> element.translated(x, y)).toList();
    }

    /** The rectangles of the icon and of the name, moved so that the top left corner of the link is at the given point. */
    public List<Rectangle2D.Double> hullAt(double x, double y) {
        return hull.stream().map(part -> new Rectangle2D.Double(part.x + x, part.y + y, part.width, part.height)).toList();
    }

    /** The outline of the icon and the name together as a closed path which starts at the middle of the top, moved so
     * that the top left corner of the link is at the given point. Where the name is wider than the icon, it is a T. */
    public List<Point2D.Double> outlineAt(double x, double y) {
        Rectangle2D.Double icon = hullAt(x, y).get(0);
        Rectangle2D.Double name = hullAt(x, y).get(1);
        Point2D.Double top = new Point2D.Double(icon.getCenterX(), icon.getMinY());
        return List.of(top,
            new Point2D.Double(icon.getMaxX(), icon.getMinY()), new Point2D.Double(icon.getMaxX(), icon.getMaxY()),
            new Point2D.Double(name.getMaxX(), name.getMinY()), new Point2D.Double(name.getMaxX(), name.getMaxY()),
            new Point2D.Double(name.getMinX(), name.getMaxY()), new Point2D.Double(name.getMinX(), name.getMinY()),
            new Point2D.Double(icon.getMinX(), icon.getMaxY()), new Point2D.Double(icon.getMinX(), icon.getMinY()),
            top);
    }
}
