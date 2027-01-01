package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.LinkArea;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** The links of a diagram once they have a place: what is drawn, where they are, and what the diagram covers now. */
class PlacedLinks {
    final List<AbstractSceneElement> elements;
    final List<LinkArea> areas;
    /** The area of everything laid out so far, including the links. Null if nothing has been. */
    final Rectangle2D.Double covered;

    PlacedLinks(List<AbstractSceneElement> elements, List<LinkArea> areas, Rectangle2D.Double covered) {
        this.elements = List.copyOf(elements);
        this.areas = List.copyOf(areas);
        this.covered = covered;
    }
}
