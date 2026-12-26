package classman.diagram.sketchdiagram.model.v001;

import java.util.Objects;

/** The start or the end of a line: a free point of the diagram, or a point glued to a shape. */
public class LineEndModel_V001 {
    /** The free point, meaningless if the end is glued. */
    public final int x;
    public final int y;
    /** The ID of the shape the end is glued to, null for a free point. */
    public final String shapeId;
    /** The percent of the circumference of the shape where the end is glued, null for the middle of the shape. */
    public final Integer percent;

    private LineEndModel_V001(int x, int y, String shapeId, Integer percent) {
        this.x = x;
        this.y = y;
        this.shapeId = shapeId;
        this.percent = percent;
    }

    public static LineEndModel_V001 free(int x, int y) {
        return new LineEndModel_V001(x, y, null, null);
    }

    /** @return an end which is glued to the middle of the shape */
    public static LineEndModel_V001 glued(String shapeId) {
        return new LineEndModel_V001(0, 0, shapeId, null);
    }

    /** @param percent how many percent of the circumference of the shape lie before the point */
    public static LineEndModel_V001 gluedAt(String shapeId, int percent) {
        return new LineEndModel_V001(0, 0, shapeId, percent);
    }

    public boolean isGlued() {
        return shapeId != null;
    }

    /** @return true if both are free points at the same place */
    public boolean isSameFreePoint(LineEndModel_V001 other) {
        return !isGlued() && !other.isGlued() && x == other.x && y == other.y;
    }

    /** @return true if both are free points at the same place, or glued to the same place of the same shape */
    public boolean isSameAs(LineEndModel_V001 other) {
        if (isGlued() != other.isGlued()) {
            return false;
        }
        return isGlued() ? shapeId.equals(other.shapeId) && Objects.equals(percent, other.percent)
            : isSameFreePoint(other);
    }
}
