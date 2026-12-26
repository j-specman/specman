package classman.diagram.common.render;

/** Circles for the scene, which has no circle: a polygon with so many corners that the eye doesn't see them. */
public final class Circles {
    private static final int CORNERS = 16;

    private Circles() {
    }

    /** @param fill a color like #f2e9c4, or null for no fill
     * @param stroke a color for the outline, or null for none */
    public static ScenePolygon at(double centerX, double centerY, double radius, String fill, String stroke) {
        double[] xs = new double[CORNERS];
        double[] ys = new double[CORNERS];
        for (int i = 0; i < CORNERS; i++) {
            double angle = 2 * Math.PI * i / CORNERS;
            xs[i] = centerX + radius * Math.cos(angle);
            ys[i] = centerY + radius * Math.sin(angle);
        }
        return new ScenePolygon(xs, ys, fill, stroke);
    }
}
