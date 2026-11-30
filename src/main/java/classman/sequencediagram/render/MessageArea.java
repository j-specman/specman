package classman.sequencediagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.SceneLine;
import classman.sequencediagram.model.v001.MessageModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** Where a message is: its arrow between two lifelines, and the area of its text, which is where the text would stand
 * if the message has none yet. */
public class MessageArea {
    public final MessageModel_V001 message;
    /** The area of the text, or the place where it would be: centered above the arrow. */
    public final Rectangle2D.Double textArea;
    public final double fromX;
    public final double toX;
    public final double arrowY;
    /** The line of the arrow as it is in the scene, so that it can be found there and drawn thicker. */
    public final SceneLine line;
    /** The arrowhead, and the dot of a lost or found message, as they are in the scene. */
    public final List<AbstractSceneElement> marks;

    public MessageArea(MessageModel_V001 message, Rectangle2D.Double textArea, double fromX, double toX, double arrowY,
                       SceneLine line, List<AbstractSceneElement> marks) {
        this.message = message;
        this.textArea = textArea;
        this.fromX = fromX;
        this.toX = toX;
        this.arrowY = arrowY;
        this.line = line;
        this.marks = List.copyOf(marks);
    }

    /** @return true if the point is in the area of the text, or at most the tolerance away from the arrow */
    public boolean contains(Point2D point, double tolerance) {
        boolean isOnArrow = Math.abs(point.getY() - arrowY) <= tolerance
            && point.getX() >= Math.min(fromX, toX) - tolerance && point.getX() <= Math.max(fromX, toX) + tolerance;
        return textArea.contains(point) || isOnArrow;
    }

    /** @return the smallest rectangle which holds the text area and the arrow, for the frame of a selected message */
    public Rectangle2D frame() {
        Rectangle2D.Double arrow = new Rectangle2D.Double(Math.min(fromX, toX), arrowY, Math.abs(toX - fromX), 0);
        return textArea.createUnion(arrow);
    }
}
