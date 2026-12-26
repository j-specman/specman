package classman.diagram.common.render;

/** The frame around an added or removed box of a diagram. */
public final class ChangeFrame {

    private ChangeFrame() {
    }

    /** The rectangle frame at the origin, in the strong color of its change set. */
    public static SceneRectangle of(double width, double height, String strongColor) {
        return new SceneRectangle(0, 0, width, height, null, strongColor, DiagramStyle.FRAME_STROKE_WIDTH)
            .keepingVisible();
    }

    /** The frame which lies completely outside the rectangle at the origin, for a shape which doesn't cover the inside
     * of the frame with a filled box. It is as thick as the part of {@link #of} which shows outside a box. */
    public static SceneRectangle around(double width, double height, String strongColor) {
        double thickness = DiagramStyle.FRAME_REACH;
        double offset = thickness / 2;
        return new SceneRectangle(-offset, -offset, width + thickness, height + thickness, null, strongColor, thickness)
            .keepingVisible();
    }
}
