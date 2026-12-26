package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;

import java.awt.geom.Rectangle2D;

/** An element of a sketch with the frame it has as it is drawn. */
final class Framed {
    final AbstractElementModel_V001 element;
    final Rectangle2D.Double frame;

    Framed(AbstractElementModel_V001 element, Rectangle2D.Double frame) {
        this.element = element;
        this.frame = frame;
    }
}
