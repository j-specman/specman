package classman.common.render;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static classman.common.render.DiagramStyle.TEXT_LEADER_DISTANCE;

/** The thin line which joins a text which the user has moved far from its line to the line, so that it is clear what
 * the text belongs to. The editor shows it while the owner of the line is selected, it is no part of the diagram. */
public final class TextLeader {
    private TextLeader() {
    }

    /**
     * @param path the points of the line the text belongs to
     * @param area where the text is, null if it has none
     * @param across the distance of the text from the line, as its place says
     * @param distanceAlong the distance along the path of the point which the place of the text belongs to
     * @return the line from that point to the closest point of the text, null if the text stands no more than
     * {@link DiagramStyle#TEXT_LEADER_DISTANCE} from its line
     */
    public static Line2D.Double of(List<? extends Point2D> path, Rectangle2D area, int across, double distanceAlong) {
        if (area == null || Math.abs(across) <= TEXT_LEADER_DISTANCE) {
            return null;
        }
        Point2D.Double onLine = PathGeometry.pointAtDistance(path, distanceAlong);
        double x = Math.max(area.getMinX(), Math.min(onLine.x, area.getMaxX()));
        double y = Math.max(area.getMinY(), Math.min(onLine.y, area.getMaxY()));
        return new Line2D.Double(onLine.x, onLine.y, x, y);
    }
}
