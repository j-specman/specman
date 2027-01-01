package classman.diagram.common.render;

import classman.diagram.common.model.v001.LinkModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** Where a link is drawn, and the link: the frame is the rectangle which the whole link takes, without the mark of a
 * change. Whoever has to find the link with the mouse, or lead a line to it, or know where it leads, asks for it. The
 * hull is the shape of what can be seen of it, the icon and the name: a line to the link ends there. */
public class LinkArea {
    public final LinkModel_V001 link;
    public final Rectangle2D.Double frame;
    public final List<Rectangle2D.Double> hull;

    public LinkArea(LinkModel_V001 link, Rectangle2D.Double frame, List<Rectangle2D.Double> hull) {
        this.link = link;
        this.frame = frame;
        this.hull = List.copyOf(hull);
    }

    /** @return the outline of the hull as a closed path which starts at the middle of the top: the icon and the name
     * together. Where the name is wider than the icon, it is a T. */
    public List<Point2D.Double> outline() {
        return outlineOf(hull);
    }

    /** @param hull the rectangle of the icon and the one of the name, in this order
     * @return the outline of both together as a closed path which starts at the middle of the top */
    public static List<Point2D.Double> outlineOf(List<Rectangle2D.Double> hull) {
        Rectangle2D.Double icon = hull.get(0);
        Rectangle2D.Double name = hull.get(1);
        Point2D.Double top = new Point2D.Double(icon.getCenterX(), icon.getMinY());
        return List.of(top,
            new Point2D.Double(icon.getMaxX(), icon.getMinY()), new Point2D.Double(icon.getMaxX(), icon.getMaxY()),
            new Point2D.Double(name.getMaxX(), name.getMinY()), new Point2D.Double(name.getMaxX(), name.getMaxY()),
            new Point2D.Double(name.getMinX(), name.getMaxY()), new Point2D.Double(name.getMinX(), name.getMinY()),
            new Point2D.Double(icon.getMinX(), icon.getMaxY()), new Point2D.Double(icon.getMinX(), icon.getMinY()),
            top);
    }

    /** @return whether the point is on the name of the link, the lower part of its frame, and not on its icon */
    public boolean isOnName(Point2D point) {
        return frame.contains(point) && point.getY() >= hull.get(1).getMinY();
    }
}
