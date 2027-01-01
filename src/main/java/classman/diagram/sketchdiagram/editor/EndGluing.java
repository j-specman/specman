package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;

import java.awt.geom.Point2D;
import java.util.function.Supplier;

/** The gluing of the end of a line while it is dragged: makes the end which the point of the drag asks for, remembering
 * the shape it is glued to now (see {@link GlueFinder}). A shape which
 * has no ID is given one when the end is glued to it, and loses it again when the end moves on or the drag is put back.
 * An end which is glued already stays as it is while the point is still at the place where it is glued, so a slight
 * movement of the mouse doesn't turn the middle of a shape into a fixed point of its border. A link is always glued
 * to its middle, as in the other diagram editors: it stays a small thing, a fixed point would look like a mistake. */
final class EndGluing {
    private final GlueFinder finder;
    private final LineEndModel_V001 before;
    private final Point2D grabbed;
    private final Supplier<String> newId;
    private AbstractElementModel_V001 held;
    private AbstractElementModel_V001 target;
    private AbstractElementModel_V001 idGivenTo;

    /** @param before the end when the drag starts
     * @param grabbed where the end stands then
     * @param newId makes up an ID which no element has */
    EndGluing(GlueFinder finder, LineEndModel_V001 before, Point2D grabbed, Supplier<String> newId) {
        this.finder = finder;
        this.before = before;
        this.grabbed = grabbed;
        this.newId = newId;
        this.held = finder.targetOf(before);
    }

    /** @return the end which is glued to what the point is on or in, null if the end is to be free there */
    LineEndModel_V001 endAt(Point2D point, double tolerance) {
        GlueSpot spot = finder.spotAt(point, tolerance, held);
        held = spot.target;
        target = spot.target;
        if (!spot.isGlued()) {
            takeIdBack();
            return null;
        }
        if (isStillWhereItWas(spot)) {
            return before;
        }
        if (spot.target instanceof LinkModel_V001) {
            return LineEndModel_V001.glued(idOf(spot.target));
        }
        return LineEndModel_V001.gluedAt(idOf(spot.target), spot.percent);
    }

    /** @return the shape the end is glued to since the drag asked for a place, null if it is free there or the drag has
     * not asked yet */
    AbstractElementModel_V001 target() {
        return target;
    }

    private boolean isStillWhereItWas(GlueSpot spot) {
        return before.isGlued() && before.shapeId.equals(spot.target.id)
            && spot.percent == finder.percentOf(spot.target, grabbed);
    }

    private String idOf(AbstractElementModel_V001 target) {
        if (idGivenTo != null && idGivenTo != target) {
            takeIdBack();
        }
        if (target.id == null) {
            target.id = newId.get();
            idGivenTo = target;
        }
        return target.id;
    }

    /** Lets the end go: nothing is glued, and the ID which was given is taken back. */
    void release() {
        target = null;
        takeIdBack();
    }

    private void takeIdBack() {
        if (idGivenTo != null) {
            idGivenTo.id = null;
            idGivenTo = null;
        }
    }
}
