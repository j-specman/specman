package classman.diagram.common.render;

public class SceneLine extends AbstractSceneElement {
    public final double x1;
    public final double y1;
    public final double x2;
    public final double y2;
    public final LinePattern pattern;
    /** True if the pattern is {@link LinePattern#DASHED}. */
    public final boolean dashed;
    /** A color like #000000. */
    public final String stroke;
    public final double strokeWidth;

    public SceneLine(double x1, double y1, double x2, double y2, boolean dashed) {
        this(x1, y1, x2, y2, dashed, DiagramStyle.STROKE, DiagramStyle.STROKE_WIDTH);
    }

    public SceneLine(double x1, double y1, double x2, double y2, boolean dashed, String stroke, double strokeWidth) {
        this(x1, y1, x2, y2, LinePattern.ofDashed(dashed), stroke, strokeWidth);
    }

    public SceneLine(double x1, double y1, double x2, double y2, LinePattern pattern, String stroke,
                     double strokeWidth) {
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        this.pattern = pattern;
        this.dashed = pattern == LinePattern.DASHED;
        this.stroke = stroke;
        this.strokeWidth = strokeWidth;
    }

    /** @return the same line with another width */
    public SceneLine withStrokeWidth(double width) {
        return new SceneLine(x1, y1, x2, y2, pattern, stroke, width);
    }

    @Override
    public SceneLine translated(double dx, double dy) {
        return new SceneLine(x1 + dx, y1 + dy, x2 + dx, y2 + dy, pattern, stroke, strokeWidth);
    }
}
