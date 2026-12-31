package classman.diagram.common.editor.shape;

import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;

import java.awt.Cursor;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** The handles which a selected shape shows: eight to change its size, at the corners and the middles of the sides, and
 * one to change the radius of the corners of a box. */
public enum ShapeHandle {
    NORTH_WEST(true, false, true, false, Cursor.NW_RESIZE_CURSOR),
    NORTH(false, false, true, false, Cursor.N_RESIZE_CURSOR),
    NORTH_EAST(false, true, true, false, Cursor.NE_RESIZE_CURSOR),
    EAST(false, true, false, false, Cursor.E_RESIZE_CURSOR),
    SOUTH_EAST(false, true, false, true, Cursor.SE_RESIZE_CURSOR),
    SOUTH(false, false, false, true, Cursor.S_RESIZE_CURSOR),
    SOUTH_WEST(true, false, false, true, Cursor.SW_RESIZE_CURSOR),
    WEST(true, false, false, false, Cursor.W_RESIZE_CURSOR),
    RADIUS(false, false, false, false, Cursor.HAND_CURSOR);

    public final boolean movesWest;
    public final boolean movesEast;
    public final boolean movesNorth;
    public final boolean movesSouth;
    public final int cursor;

    ShapeHandle(boolean movesWest, boolean movesEast, boolean movesNorth, boolean movesSouth, int cursor) {
        this.movesWest = movesWest;
        this.movesEast = movesEast;
        this.movesNorth = movesNorth;
        this.movesSouth = movesSouth;
        this.cursor = cursor;
    }

    /** @return true if dragging the handle can change the height */
    public boolean changesHeight() {
        return movesNorth || movesSouth;
    }

    /** @return true for the handles at the corners, which change width and height together */
    public boolean isCorner() {
        return (movesWest || movesEast) && changesHeight();
    }

    /** @return the handles of the shape: the size handles, and for a box the radius handle at the end */
    public static List<ShapeHandle> of(AbstractShapeModel_V001 shape) {
        List<ShapeHandle> handles = sizeHandles();
        if (shape instanceof BoxModel_V001) {
            handles.add(RADIUS);
        }
        return handles;
    }

    /** @return the eight handles which change a size */
    public static List<ShapeHandle> sizeHandles() {
        List<ShapeHandle> handles = new ArrayList<>(List.of(values()));
        handles.remove(RADIUS);
        return handles;
    }

    /** @return where the handle stands on the shape, which is drawn in the frame
     * @param radius the radius of the corners, only the radius handle depends on it: it stands on the top edge where the
     * rounding of the top left corner begins, so at radius 0 on the handle of the corner */
    public Point2D.Double pointOn(Rectangle2D frame, int radius) {
        return switch (this) {
            case NORTH_WEST -> new Point2D.Double(frame.getMinX(), frame.getMinY());
            case NORTH -> new Point2D.Double(frame.getCenterX(), frame.getMinY());
            case NORTH_EAST -> new Point2D.Double(frame.getMaxX(), frame.getMinY());
            case EAST -> new Point2D.Double(frame.getMaxX(), frame.getCenterY());
            case SOUTH_EAST -> new Point2D.Double(frame.getMaxX(), frame.getMaxY());
            case SOUTH -> new Point2D.Double(frame.getCenterX(), frame.getMaxY());
            case SOUTH_WEST -> new Point2D.Double(frame.getMinX(), frame.getMaxY());
            case WEST -> new Point2D.Double(frame.getMinX(), frame.getCenterY());
            case RADIUS -> new Point2D.Double(frame.getMinX() + radius, frame.getMinY());
        };
    }
}
