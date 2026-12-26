package classman.diagram.classdiagram.render;

import classman.diagram.common.render.BoxAttachTarget;

import java.awt.geom.Rectangle2D;

/** A class: the line ends at the border of the box, on the way to the middle of the box. Its own type tells it from the
 * other targets in the index. */
public class ClassAttachTarget extends BoxAttachTarget {

    public ClassAttachTarget(Rectangle2D.Double classArea) {
        super(classArea);
    }
}
