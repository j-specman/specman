package classman.diagram.common.render;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.IntFunction;

/** Turns clean shapes into shapes which look drawn by hand: boxes, ellipses, lines and polygons are drawn with a pen
 * which misses its place a little and swings, big ones twice. The result are scene elements again, so painters and the
 * SVG writer need nothing new. What is wobbly of an element is made up from its ID, or, without one, from its size, so
 * that the same element always looks the same, on the screen and in an export, and keeps its look when it is moved.
 * Texts, icons and the rest stay as they are. */
public final class SketchyLook {
    /** How far the pen misses and swings, as a part of what the pen would do at full size. */
    private static final double ROUGHNESS = 0.35;
    /** The length of the diagonal of an outline from which the pen goes along it twice. */
    private static final double DOUBLE_FROM = 120;

    private SketchyLook() {
    }

    /** @param id the ID of the element the scene elements are drawn for; its look follows from it, so equal elements look
     * different, and it is kept when the element is resized. Null for an element without an ID: its look is made up
     * from its size, and not from its position, so that moving changes nothing
     * @return the elements which look drawn by hand, in the same order, each in the place of the one it replaces */
    public static List<AbstractSceneElement> of(List<AbstractSceneElement> elements, String id) {
        List<AbstractSceneElement> drawn = new ArrayList<>();
        for (int index = 0; index < elements.size(); index++) {
            Long idSeed = id == null ? null : 31L * id.hashCode() + index;
            drawn.addAll(of(elements.get(index), idSeed));
        }
        return drawn;
    }

    private static List<AbstractSceneElement> of(AbstractSceneElement element, Long idSeed) {
        if (element instanceof SceneRectangle rectangle) {
            return outlined(rectangle.fill, rectangle.stroke, rectangle.strokeWidth, rectangle.pattern,
                seed(idSeed, rectangle.width, rectangle.height),
                pass -> SketchyOutline.rectangle(rectangle.x, rectangle.y, rectangle.width, rectangle.height,
                    rectangle.cornerRadius));
        }
        if (element instanceof SceneEllipse ellipse) {
            return outlined(ellipse.fill, ellipse.stroke, ellipse.strokeWidth, ellipse.pattern,
                seed(idSeed, ellipse.width, ellipse.height),
                pass -> SketchyOutline.ellipse(ellipse.x, ellipse.y, ellipse.width, ellipse.height, pass * 1.7));
        }
        if (element instanceof SceneLine line) {
            double[] xs = {line.x1, line.x2};
            double[] ys = {line.y1, line.y2};
            return outlined(null, line.stroke, line.strokeWidth, line.pattern, seed(idSeed, xs, ys),
                pass -> SketchyOutline.corners(xs, ys, false));
        }
        if (element instanceof ScenePolyline polyline) {
            return outlined(null, polyline.stroke, polyline.strokeWidth, polyline.pattern,
                seed(idSeed, polyline.xs, polyline.ys), pass -> SketchyOutline.corners(polyline.xs, polyline.ys, false));
        }
        if (element instanceof ScenePolygon polygon) {
            return outlined(polygon.fill, polygon.stroke, polygon.strokeWidth, polygon.pattern,
                seed(idSeed, polygon.xs, polygon.ys), pass -> SketchyOutline.corners(polygon.xs, polygon.ys, true));
        }
        return List.of(element);
    }

    private static List<AbstractSceneElement> outlined(String fill, String stroke, double strokeWidth,
                                                       LinePattern pattern, long seed,
                                                       IntFunction<SketchyOutline> outlineOfPass) {
        Random random = new Random(seed);
        int strokes = outlineOfPass.apply(0).diagonal() >= DOUBLE_FROM ? 2 : 1;
        List<double[][]> traces = new ArrayList<>();
        for (int pass = 0; pass < strokes; pass++) {
            SketchyOutline outline = outlineOfPass.apply(pass);
            traces.add(new SketchyStroke(random, outline.diagonal(), ROUGHNESS).follow(outline));
        }
        List<AbstractSceneElement> drawn = new ArrayList<>();
        if (fill != null) {
            drawn.add(new ScenePolygon(traces.get(0)[0], traces.get(0)[1], fill, null, strokeWidth));
        }
        if (stroke != null) {
            for (double[][] trace : traces) {
                drawn.add(new ScenePolyline(trace[0], trace[1], pattern, stroke, strokeWidth));
            }
        }
        return drawn;
    }

    private static long seed(Long idSeed, double... size) {
        return idSeed != null ? idSeed : Arrays.hashCode(Arrays.stream(size).mapToLong(Math::round).toArray());
    }

    /** @return a seed made up from the points relative to the first one, so that moving an element changes nothing */
    private static long seed(Long idSeed, double[] xs, double[] ys) {
        if (idSeed != null) {
            return idSeed;
        }
        double[] relativeXs = new double[xs.length];
        double[] relativeYs = new double[ys.length];
        for (int index = 0; index < xs.length; index++) {
            relativeXs[index] = xs[index] - xs[0];
            relativeYs[index] = ys[index] - ys[0];
        }
        return 31L * seed(null, relativeXs) + seed(null, relativeYs);
    }
}
