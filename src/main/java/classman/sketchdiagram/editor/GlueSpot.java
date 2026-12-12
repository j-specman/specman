package classman.sketchdiagram.editor;

import classman.common.model.v001.AbstractElementModel_V001;

/** Where the end of a line which is dragged to a point would be glued: to a place of a shape, or to nothing. */
final class GlueSpot {
    static final GlueSpot FREE = new GlueSpot(null, null);

    /** The shape or closed line the end would be glued to, null if it stays free. */
    final AbstractElementModel_V001 target;
    /** The percent of the circumference of the target, null for its middle. */
    final Integer percent;

    private GlueSpot(AbstractElementModel_V001 target, Integer percent) {
        this.target = target;
        this.percent = percent;
    }

    static GlueSpot middleOf(AbstractElementModel_V001 target) {
        return new GlueSpot(target, null);
    }

    static GlueSpot at(AbstractElementModel_V001 target, int percent) {
        return new GlueSpot(target, percent);
    }

    boolean isGlued() {
        return target != null;
    }
}
