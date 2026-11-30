package classman.sequencediagram.render;

import classman.sequencediagram.model.v001.ActivationModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** Where an activation is: its bar on the lifeline. */
public class ActivationArea {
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

    /** @return true if the point is on the bar */
    public boolean contains(Point2D point) {
        return bar.contains(point);
    }
}
