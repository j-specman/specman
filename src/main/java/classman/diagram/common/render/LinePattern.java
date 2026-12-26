package classman.diagram.common.render;

import static classman.diagram.common.render.DiagramStyle.DASH_GAP;
import static classman.diagram.common.render.DiagramStyle.DASH_LENGTH;
import static classman.diagram.common.render.DiagramStyle.DOT_GAP_FACTOR;
import static classman.diagram.common.render.DiagramStyle.MIN_DOT_LENGTH;

/** How the outline or the line of a scene element is drawn. */
public enum LinePattern {
    SOLID,
    DASHED,
    DOTTED;

    /** @return the dashed pattern as an enum, as old code says it with a boolean */
    public static LinePattern ofDashed(boolean dashed) {
        return dashed ? DASHED : SOLID;
    }

    /** @return the lengths of line and gap in turn, or null for a solid line. A dot is as long as the line is wide, so
     * thick dotted lines keep their look. */
    public float[] dashes(double strokeWidth) {
        switch (this) {
            case DASHED:
                return new float[] {DASH_LENGTH, DASH_GAP};
            case DOTTED:
                float dot = (float) Math.max(strokeWidth, MIN_DOT_LENGTH);
                return new float[] {dot, DOT_GAP_FACTOR * dot};
            default:
                return null;
        }
    }
}
