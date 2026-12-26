package classman.diagram.common.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** One stroke of the pen along an outline: the anchors miss their place a little, and the line between them is cut into
 * short pieces and swings slowly to both sides, so that straight lines are not quite straight. */
final class SketchyStroke {
    private static final double PIECE = 4;
    private static final double MISS = 1.4;
    private static final double SWING = 1.0;
    private static final double FULL_SIZE = 80;
    private static final double LEAST_SCALE = 0.25;
    private static final double LONG_WAVE = 60;
    private static final double SHORT_WAVE = 25;

    private final Random random;
    private final double scale;
    private final double roughness;
    private final double[] phases = new double[4];
    private final double[] longWaves = new double[2];
    private final double[] shortWaves = new double[2];

    SketchyStroke(Random random, double diagonal, double roughness) {
        this.roughness = roughness;
        this.random = random;
        this.scale = Math.max(LEAST_SCALE, Math.min(1, diagonal / FULL_SIZE));
        for (int index = 0; index < phases.length; index++) {
            phases[index] = random.nextDouble() * 2 * Math.PI;
        }
        for (int index = 0; index < 2; index++) {
            longWaves[index] = LONG_WAVE * (1 + random.nextDouble());
            shortWaves[index] = SHORT_WAVE * (1 + random.nextDouble());
        }
    }

    /** @return the x values in the first array and the y values in the second, a line to be drawn through them */
    double[][] follow(SketchyOutline outline) {
        int count = outline.xs.length;
        double[] missX = new double[count];
        double[] missY = new double[count];
        missAnchors(outline, missX, missY);
        List<double[]> points = new ArrayList<>();
        double distance = 0;
        int pieces = outline.isClosed ? count : count - 1;
        for (int index = 0; index < pieces; index++) {
            int next = (index + 1) % count;
            distance = addPiece(points, outline, missX, missY, index, next, distance);
        }
        points.add(endPoint(outline, missX, missY, distance));
        return split(points);
    }

    private void missAnchors(SketchyOutline outline, double[] missX, double[] missY) {
        int count = outline.xs.length;
        boolean[] isSet = new boolean[count];
        for (int index = 0; index < count; index++) {
            if (outline.isAnchor[index]) {
                missX[index] = (random.nextDouble() * 2 - 1) * MISS * roughness * scale;
                missY[index] = (random.nextDouble() * 2 - 1) * MISS * roughness * scale;
                isSet[index] = true;
            }
        }
        for (int index = 0; index < count; index++) {
            if (!isSet[index]) {
                fillBetweenAnchors(outline, missX, missY, index);
            }
        }
    }

    /** The points between two anchors miss their place by the part of the way between the misses of the anchors. */
    private void fillBetweenAnchors(SketchyOutline outline, double[] missX, double[] missY, int index) {
        int count = outline.xs.length;
        int before = index;
        while (before > 0 && !outline.isAnchor[before]) {
            before--;
        }
        int after = index;
        while (after < count - 1 && !outline.isAnchor[after]) {
            after++;
        }
        if (!outline.isAnchor[before] || !outline.isAnchor[after]) {
            return;
        }
        double part = (double) (index - before) / (after - before);
        missX[index] = missX[before] + (missX[after] - missX[before]) * part;
        missY[index] = missY[before] + (missY[after] - missY[before]) * part;
    }

    private double addPiece(List<double[]> points, SketchyOutline outline, double[] missX, double[] missY, int from,
                            int to, double distanceBefore) {
        double length = Math.hypot(outline.xs[to] - outline.xs[from], outline.ys[to] - outline.ys[from]);
        int parts = Math.max(1, (int) Math.ceil(length / PIECE));
        for (int part = 0; part < parts; part++) {
            double along = (double) part / parts;
            double distance = distanceBefore + length * along;
            double x = outline.xs[from] + (outline.xs[to] - outline.xs[from]) * along
                + (missX[from] + (missX[to] - missX[from]) * along) + swing(distance, 0);
            double y = outline.ys[from] + (outline.ys[to] - outline.ys[from]) * along
                + (missY[from] + (missY[to] - missY[from]) * along) + swing(distance, 2);
            points.add(new double[] {x, y});
        }
        return distanceBefore + length;
    }

    /** The last point of the line: for a closed outline the first one again, which the pen misses anew. */
    private double[] endPoint(SketchyOutline outline, double[] missX, double[] missY, double distance) {
        int last = outline.isClosed ? 0 : outline.xs.length - 1;
        double missLastX = outline.isClosed ? (random.nextDouble() * 2 - 1) * MISS * roughness * scale : missX[last];
        double missLastY = outline.isClosed ? (random.nextDouble() * 2 - 1) * MISS * roughness * scale : missY[last];
        return new double[] {outline.xs[last] + missLastX + swing(distance, 0),
            outline.ys[last] + missLastY + swing(distance, 2)};
    }

    private double swing(double distance, int phaseIndex) {
        int wave = phaseIndex / 2;
        double slow = Math.sin(2 * Math.PI * distance / longWaves[wave] + phases[phaseIndex]);
        double quick = Math.sin(2 * Math.PI * distance / shortWaves[wave] + phases[phaseIndex + 1]);
        return (0.65 * slow + 0.35 * quick) * SWING * roughness * scale;
    }

    private static double[][] split(List<double[]> points) {
        double[] xs = new double[points.size()];
        double[] ys = new double[points.size()];
        for (int index = 0; index < points.size(); index++) {
            xs[index] = points.get(index)[0];
            ys[index] = points.get(index)[1];
        }
        return new double[][] {xs, ys};
    }
}
