package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** The anchor lines of a diagram once they are laid out: what is drawn, where they are, and what they cover. */
class PlacedAnchorLines {
    final List<AbstractSceneElement> elements;
    final List<AnchorLineArea> areas;
    /** The area of all lines, null if there are none. */
    final Rectangle2D.Double covered;

    PlacedAnchorLines(List<AbstractSceneElement> elements, List<AnchorLineArea> areas, Rectangle2D.Double covered) {
        this.elements = List.copyOf(elements);
        this.areas = List.copyOf(areas);
        this.covered = covered;
    }
}
