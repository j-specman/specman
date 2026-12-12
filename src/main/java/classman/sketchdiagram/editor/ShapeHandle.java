package classman.sketchdiagram.editor;

import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.sketchdiagram.model.v001.BoxModel_V001;

import java.awt.Cursor;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** The handles which a selected shape shows: eight to change its size, at the corners and the middles of the sides, and
 * one to change the radius of the corners of a box. */
enum ShapeHandle {
    NORTH_WEST(true, false, true, false, Cursor.NW_RESIZE_CURSOR),
    NORTH(false, false, true, false, Cursor.N_RESIZE_CURSOR),
    NORTH_EAST(false, true, true, false, Cursor.NE_RESIZE_CURSOR),
    EAST(false, true, false, false, Cursor.E_RESIZE_CURSOR),
    SOUTH_EAST(false, true, false, true, Cursor.SE_RESIZE_CURSOR),
    SOUTH(false, false, false, true, Cursor.S_RESIZE_CURSOR),
    SOUTH_WEST(true, false, false, true, Cursor.SW_RESIZE_CURSOR),
    WEST(true, false, false, false, Cursor.W_RESIZE_CURSOR),
    RADIUS(false, false, false, false, Cursor.HAND_CURSOR);

    /** How far right of the corner, in units of the diagram, the radius handle stands when the radius is 0. */
    static final int RADIUS_HANDLE_OFFSET = 14;

    final boolean movesWest;
    final boolean movesEast;
    final boolean movesNorth;
    final boolean movesSouth;
    final int cursor;

    ShapeHandle(boolean movesWest, boolean movesEast, boolean movesNorth, boolean movesSouth, int cursor) {
        this.movesWest = movesWest;
        this.movesEast = movesEast;
        this.movesNorth = movesNorth;
        this.movesSouth = movesSouth;
        this.cursor = cursor;
    }

    /** @return true if dragging the handle can change the height */
    boolean changesHeight() {
        return movesNorth || movesSouth;
    }

    /** @return the handles of the shape: the size handles, and for a box the radius handle at the end */
    static List<ShapeHandle> of(AbstractShapeModel_V001 shape) {
        List<ShapeHandle> handles = new ArrayList<>(List.of(values()));
        if (!(shape instanceof BoxModel_V001)) {
            handles.remove(RADIUS);
        }
        return handles;
    }

    /** @return where the handle stands on the shape, which is drawn in the frame
     * @param radius the radius of the corners, only the radius handle depends on it */
    Point2D.Double pointOn(Rectangle2D frame, int radius) {
        return switch (this) {
            case NORTH_WEST -> new Point2D.Double(frame.getMinX(), frame.getMinY());
            case NORTH -> new Point2D.Double(frame.getCenterX(), frame.getMinY());
            case NORTH_EAST -> new Point2D.Double(frame.getMaxX(), frame.getMinY());
            case EAST -> new Point2D.Double(frame.getMaxX(), frame.getCenterY());
            case SOUTH_EAST -> new Point2D.Double(frame.getMaxX(), frame.getMaxY());
            case SOUTH -> new Point2D.Double(frame.getCenterX(), frame.getMaxY());
            case SOUTH_WEST -> new Point2D.Double(frame.getMinX(), frame.getMaxY());
            case WEST -> new Point2D.Double(frame.getMinX(), frame.getCenterY());
            case RADIUS -> new Point2D.Double(frame.getMinX() + RADIUS_HANDLE_OFFSET + radius, frame.getMinY());
        };
    }
}
