package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** The notes of a diagram once they have a place: what is drawn, where they are, and what the diagram covers now. */
class PlacedNotes {
    final List<AbstractSceneElement> elements;
    final List<NoteArea> areas;
    /** The area of everything laid out so far, including the notes. Null if nothing has been. */
    final Rectangle2D.Double covered;

    PlacedNotes(List<AbstractSceneElement> elements, List<NoteArea> areas, Rectangle2D.Double covered) {
        this.elements = List.copyOf(elements);
        this.areas = List.copyOf(areas);
        this.covered = covered;
    }
}
