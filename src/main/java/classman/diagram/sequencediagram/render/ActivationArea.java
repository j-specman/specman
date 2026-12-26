package classman.diagram.sequencediagram.render;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_MIN_HEIGHT;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_NESTING_SHIFT;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_OVERHANG_BOTTOM;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_OVERHANG_TOP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_WIDTH;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.SELF_LOOP_HEIGHT;

/** Where an activation is: its bar on the lifeline. */
public class ActivationArea {
    /** The space which the editor leaves between the bottom of a bar and the bottom of the bar which holds it. */
    public static final double NESTING_GAP = ACTIVATION_OVERHANG_BOTTOM;
    /** The least distance which the editor leaves between the arrow which starts a bar and the self message which leaves
     * from that bar and starts a nested one. */
    public static final double NESTED_START_GAP = ACTIVATION_WIDTH;

    public final ActivationModel_V001 activation;
    /** The bar, shifted right of the middle of the lifeline by its level. */
    public final Rectangle2D.Double bar;
    /** 0 for a bar which stands on the lifeline, 1 for one which overlaps it and stands right of it, and so on. */
    public final int level;

    public ActivationArea(ActivationModel_V001 activation, Rectangle2D.Double bar, int level) {
        this.activation = activation;
        this.bar = bar;
        this.level = level;
    }

    /** @return the bottom of a bar which starts at the top and ends at the message whose arrow is at endArrowY, without
     * an extension and if it isn't cut off at the end of its lifeline: a little below that arrow, but not so near the
     * top that the bar is shorter than its least height */
    public static double bottomEndingAt(double top, double endArrowY) {
        return Math.max(endArrowY + ACTIVATION_OVERHANG_BOTTOM, top + ACTIVATION_MIN_HEIGHT);
    }

    /** @return where a new short bar would stand on the lifeline for a message whose arrow is at arrowY: the size of a
     * bar which the editor adds, nested in as many bars as the level says */
    public static Rectangle2D.Double newBarFrame(double lifelineX, double arrowY, int level) {
        return new Rectangle2D.Double(lifelineX - ACTIVATION_WIDTH / 2 + level * ACTIVATION_NESTING_SHIFT,
            arrowY - ACTIVATION_OVERHANG_TOP, ACTIVATION_WIDTH, ACTIVATION_MIN_HEIGHT);
    }

    /** @return where the bar would stand which a synchronous message from a lifeline to itself starts, if its arrow leaves
     * at departureY: at the arrow which comes back, nested in as many bars as the level says */
    public static Rectangle2D.Double newBarFrameOfSelfMessage(double lifelineX, double departureY, int level) {
        return newBarFrame(lifelineX, departureY + SELF_LOOP_HEIGHT, level);
    }

    /** @return true if the point is on the bar */
    public boolean contains(Point2D point) {
        return bar.contains(point);
    }
}
