package classman.diagram.common.render;

import java.util.ArrayList;
import java.util.List;

/** The course of a line which a pen is going to follow: the points of a shape, with the corners (anchors) which the pen
 * hits one by one, and the points between them which only give the course. */
final class SketchyOutline {
    private static final double ARC_STEP = Math.PI / 8;
    private static final double OVERSHOOT = 0.25;

    final double[] xs;
    final double[] ys;
    /** True for the points where the pen sets down or turns: they miss their place a little, the other points follow. */
    final boolean[] isAnchor;
    /** True if the last point is followed by a piece to the first one. */
    final boolean isClosed;

    private SketchyOutline(List<double[]> points, boolean isClosed) {
        this.xs = new double[points.size()];
        this.ys = new double[points.size()];
        this.isAnchor = new boolean[points.size()];
        this.isClosed = isClosed;
        for (int index = 0; index < points.size(); index++) {
            xs[index] = points.get(index)[0];
            ys[index] = points.get(index)[1];
            isAnchor[index] = points.get(index)[2] != 0;
        }
    }

    /** A line or polygon whose points are all corners. */
    static SketchyOutline corners(double[] xs, double[] ys, boolean isClosed) {
        List<double[]> points = new ArrayList<>();
        for (int index = 0; index < xs.length; index++) {
            points.add(new double[] {xs[index], ys[index], 1});
        }
        return new SketchyOutline(points, isClosed);
    }

    /** A rectangle; the round corners are curves between the anchors where its sides end. */
    static SketchyOutline rectangle(double x, double y, double width, double height, double radius) {
        double r = Math.min(radius, Math.min(width, height) / 2);
        List<double[]> points = new ArrayList<>();
        addCorner(points, x + r, y + r, r, Math.PI, x, y);
        addCorner(points, x + width - r, y + r, r, 1.5 * Math.PI, x + width, y);
        addCorner(points, x + width - r, y + height - r, r, 0, x + width, y + height);
        addCorner(points, x + r, y + height - r, r, 0.5 * Math.PI, x, y + height);
        return new SketchyOutline(points, true);
    }

    private static void addCorner(List<double[]> points, double centerX, double centerY, double radius, double from,
                                  double sharpX, double sharpY) {
        if (radius <= 0) {
            points.add(new double[] {sharpX, sharpY, 1});
            return;
        }
        int steps = (int) Math.ceil(Math.PI / 2 / ARC_STEP);
        for (int step = 0; step <= steps; step++) {
            double angle = from + Math.PI / 2 * step / steps;
            boolean isEnd = step == 0 || step == steps;
            points.add(new double[] {centerX + radius * Math.cos(angle), centerY + radius * Math.sin(angle),
                isEnd ? 1 : 0});
        }
    }

    /** An ellipse which is drawn round once and a bit more, from an angle on, as a hand does it: the end passes the
     * start. */
    static SketchyOutline ellipse(double x, double y, double width, double height, double startAngle) {
        double centerX = x + width / 2;
        double centerY = y + height / 2;
        double circumference = Math.PI * (width + height) / 2;
        int steps = Math.max(12, (int) Math.ceil(circumference / 5));
        double sweep = 2 * Math.PI * (1 + OVERSHOOT);
        List<double[]> points = new ArrayList<>();
        for (int step = 0; step <= steps; step++) {
            double angle = startAngle + sweep * step / steps;
            boolean isEnd = step == 0 || step == steps;
            points.add(new double[] {centerX + width / 2 * Math.cos(angle), centerY + height / 2 * Math.sin(angle),
                isEnd ? 1 : 0});
        }
        return new SketchyOutline(points, false);
    }

    /** @return the length of the diagonal of the box around the points */
    double diagonal() {
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (int index = 0; index < xs.length; index++) {
            minX = Math.min(minX, xs[index]);
            maxX = Math.max(maxX, xs[index]);
            minY = Math.min(minY, ys[index]);
            maxY = Math.max(maxY, ys[index]);
        }
        return Math.hypot(maxX - minX, maxY - minY);
    }
}
