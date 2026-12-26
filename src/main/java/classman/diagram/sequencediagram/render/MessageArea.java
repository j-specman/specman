package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Where a message is: its arrow between two lifelines, or its loop from a lifeline to itself, and the area of its text,
 * which is where the text would stand if the message has none yet. */
public class MessageArea {
    /** How much room the text of a message needs below the arrow of the row above it. */
    public static final double ROW_CLEARANCE = SequenceDiagramStyle.ROW_CLEARANCE;
    /** The least distance between the middle of the dot of a lost or found message and the lifeline at the other end of
     * its arrow: the dot stays clear of the bars there. */
    public static final double MIN_OPEN_END_DISTANCE = SequenceDiagramStyle.OPEN_END_DISTANCE / 2;
    /** The radius of the dot of a lost or found message. */
    public static final double OPEN_END_RADIUS = SequenceDiagramStyle.OPEN_END_RADIUS;
    public final MessageModel_V001 message;
    /** The area of the text, or the place where it would be: centered above the arrow. */
    public final Rectangle2D.Double textArea;
    /** The x where the arrow starts. */
    public final double fromX;
    /** The x where the arrow ends. */
    public final double toX;
    /** The y where the arrow starts, for a self message the y of the arrow which leaves. */
    public final double arrowY;
    /** The y where the arrow ends, the same as {@link #arrowY} except for a self message, which comes back lower. */
    public final double arrivalY;
    /** The line of the arrow as it is in the scene, so that it can be found there and drawn thicker. A line, or for a
     * self message a polyline. */
    public final AbstractSceneElement line;
    /** The arrowhead, and the dot of a lost or found message, as they are in the scene. */
    public final List<AbstractSceneElement> marks;
    private final List<Point2D.Double> path;

    /** @param path the points of the arrow from its start to its end, two for a straight arrow, four for a loop */
    public MessageArea(MessageModel_V001 message, Rectangle2D.Double textArea, List<Point2D.Double> path,
                       AbstractSceneElement line, List<AbstractSceneElement> marks) {
        this.message = message;
        this.textArea = textArea;
        this.path = List.copyOf(path);
        this.fromX = path.get(0).x;
        this.toX = path.get(path.size() - 1).x;
        this.arrowY = path.get(0).y;
        this.arrivalY = path.get(path.size() - 1).y;
        this.line = line;
        this.marks = List.copyOf(marks);
    }

    /** @return true if the message is lost or found and the point is on its dot, or at most the tolerance away from it */
    public boolean isOnOpenEnd(Point2D point, double tolerance) {
        if (!message.isLost() && !message.isFound()) {
            return false;
        }
        return Math.hypot(point.getX() - openEndX(), point.getY() - arrowY) <= OPEN_END_RADIUS + tolerance;
    }

    /** @return the x of the middle of the dot of a lost or found message */
    public double openEndX() {
        return message.isFound() ? fromX : toX;
    }

    /** @return the points of the arrow from its start to its end, along which the text and anchor lines are placed */
    public List<Point2D> path() {
        return new ArrayList<>(path);
    }

    /** @return the y where the start (true) or the end (false) of the arrow is */
    public double yOf(boolean atStart) {
        return atStart ? arrowY : arrivalY;
    }

    /** @return the line of the arrow with another width */
    public AbstractSceneElement lineWithStrokeWidth(double width) {
        if (line instanceof ScenePolyline polyline) {
            return polyline.withStrokeWidth(width).withRoundCorners();
        }
        return ((SceneLine) line).withStrokeWidth(width);
    }

    /** @return true if the point is in the area of the text, or at most the tolerance away from the arrow */
    public boolean contains(Point2D point, double tolerance) {
        return textArea.contains(point) || isOnArrow(point, tolerance);
    }

    private boolean isOnArrow(Point2D point, double tolerance) {
        for (int i = 1; i < path.size(); i++) {
            Rectangle2D.Double segment = segmentBox(path.get(i - 1), path.get(i), tolerance);
            if (segment.contains(point)) {
                return true;
            }
        }
        return false;
    }

    private Rectangle2D.Double segmentBox(Point2D.Double from, Point2D.Double to, double tolerance) {
        double left = Math.min(from.x, to.x) - tolerance;
        double top = Math.min(from.y, to.y) - tolerance;
        return new Rectangle2D.Double(left, top, Math.abs(to.x - from.x) + 2 * tolerance,
            Math.abs(to.y - from.y) + 2 * tolerance);
    }

    /** @return the smallest rectangle which holds the text area and the arrow, for the frame of a selected message */
    public Rectangle2D frame() {
        Rectangle2D arrow = new Rectangle2D.Double(path.get(0).x, path.get(0).y, 0, 0);
        for (Point2D.Double point : path) {
            arrow.add(point);
        }
        return textArea.createUnion(arrow);
    }
}
