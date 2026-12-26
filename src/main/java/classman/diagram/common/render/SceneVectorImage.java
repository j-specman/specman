package classman.diagram.common.render;

/** A vector graphic in a rectangle of the diagram, like the icon of a stereotype. */
public class SceneVectorImage extends AbstractSceneElement {
    public final double x;
    public final double y;
    public final double width;
    public final double height;
    public final VectorImage image;
    /** 1 for a graphic which is painted as it is, less for a faded one. */
    public final double opacity;

    public SceneVectorImage(double x, double y, double width, double height, VectorImage image) {
        this(x, y, width, height, image, 1);
    }

    private SceneVectorImage(double x, double y, double width, double height, VectorImage image, double opacity) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.image = image;
        this.opacity = opacity;
    }

    /** @return the same graphic painted with the given opacity, 1 being as it is and 0 not to be seen */
    public SceneVectorImage faded(double newOpacity) {
        return new SceneVectorImage(x, y, width, height, image, newOpacity);
    }

    @Override
    public SceneVectorImage translated(double dx, double dy) {
        return new SceneVectorImage(x + dx, y + dy, width, height, image, opacity);
    }
}
