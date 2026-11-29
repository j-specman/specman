package classman.common.render;

/** The frame around an added or removed box of a diagram. */
public final class ChangeFrame {

    private ChangeFrame() {
    }

    /** The rectangle frame at the origin, in the strong color of its change set. */
    public static SceneRectangle of(double width, double height, String strongColor) {
        return new SceneRectangle(0, 0, width, height, null, strongColor, DiagramStyle.FRAME_STROKE_WIDTH)
            .keepingVisible();
    }
}
