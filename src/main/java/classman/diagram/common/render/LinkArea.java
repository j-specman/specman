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

    /** @return whether the point is on the name of the link, the lower part of its frame, and not on its icon */
    public boolean isOnName(Point2D point) {
        return frame.contains(point) && point.getY() >= hull.get(1).getMinY();
    }
}
