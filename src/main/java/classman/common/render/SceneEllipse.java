package classman.common.render;

/** An ellipse which fills the rectangle given by x, y, width and height. */
public class SceneEllipse extends AbstractSceneElement {
    public final double x;
    public final double y;
    public final double width;
    public final double height;
    /** A color like #f2e9c4, or null for no fill. */
    public final String fill;
    /** A color like #000000, or null for no outline. */
    public final String stroke;
    public final double strokeWidth;
    public final LinePattern pattern;

    public SceneEllipse(double x, double y, double width, double height, String fill, String stroke,
                        double strokeWidth) {
        this(x, y, width, height, fill, stroke, strokeWidth, LinePattern.SOLID);
    }

    private SceneEllipse(double x, double y, double width, double height, String fill, String stroke,
                         double strokeWidth, LinePattern pattern) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.fill = fill;
        this.stroke = stroke;
        this.strokeWidth = strokeWidth;
        this.pattern = pattern;
    }

    /** @return the same ellipse with an outline drawn in another pattern */
    public SceneEllipse withPattern(LinePattern newPattern) {
        return new SceneEllipse(x, y, width, height, fill, stroke, strokeWidth, newPattern);
    }

    @Override
    public SceneEllipse translated(double dx, double dy) {
        return new SceneEllipse(x + dx, y + dy, width, height, fill, stroke, strokeWidth, pattern);
    }
}
