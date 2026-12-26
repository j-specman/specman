package classman.diagram.sketchdiagram.model.v001;

/** A rectangle, with rounded corners if it has a radius. */
public class BoxModel_V001 extends AbstractOutlinedShapeModel_V001 {
    /** The corner radius in pixels, 0 for sharp corners. */
    public int radius;

    public BoxModel_V001(int x, int y, int width) {
        super(x, y, width);
    }
}
