package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;

/** Where the end of a line which is dragged to a point would be glued: to a place on the border of a shape, or to
 * nothing. */
final class GlueSpot {
    static final GlueSpot FREE = new GlueSpot(null, 0);

    /** The shape or closed line the end would be glued to, null if it stays free. */
    final AbstractElementModel_V001 target;
    /** The percent of the circumference of the target, meaningless if the end stays free. */
    final int percent;

    private GlueSpot(AbstractElementModel_V001 target, int percent) {
        this.target = target;
        this.percent = percent;
    }

    static GlueSpot at(AbstractElementModel_V001 target, int percent) {
        return new GlueSpot(target, percent);
    }

    boolean isGlued() {
        return target != null;
    }
}
