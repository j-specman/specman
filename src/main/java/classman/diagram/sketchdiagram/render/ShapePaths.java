package classman.diagram.sketchdiagram.render;

import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.BoxModel_V001;
import classman.diagram.sketchdiagram.model.v001.EllipseModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.sketchdiagram.render.SketchDiagramStyle.CORNER_STEPS;
import static classman.diagram.sketchdiagram.render.SketchDiagramStyle.ELLIPSE_STEPS;

/** The borders of shapes as closed paths, to find points on them. Every path starts at the middle of the top side, runs
 * clockwise and ends where it started. */
public final class ShapePaths {
    private static final double TOP = -Math.PI / 2;
    private static final double QUARTER = Math.PI / 2;

    private ShapePaths() {
    }

    /** @return the border of a laid out box, ellipse or text field */
    public static List<Point2D.Double> of(ShapeLayout layout) {
        return of(layout.shape, layout.frame);
    }

    /** @return the border of the shape, which is drawn in the frame */
    public static List<Point2D.Double> of(AbstractShapeModel_V001 shape, Rectangle2D frame) {
        if (shape instanceof EllipseModel_V001) {
            return ellipse(frame);
        }
        return rectangle(frame, shape instanceof BoxModel_V001 box ? box.radius : 0);
    }

    /** @param radius the radius of the corners, 0 for sharp ones; a radius larger than half a side is cut to half */
    public static List<Point2D.Double> rectangle(Rectangle2D frame, double radius) {
        double corner = Math.max(0, Math.min(radius, Math.min(frame.getWidth(), frame.getHeight()) / 2));
        List<Point2D.Double> path = new ArrayList<>();
        path.add(new Point2D.Double(frame.getCenterX(), frame.getMinY()));
        addCorner(path, frame.getMaxX() - corner, frame.getMinY() + corner, corner, TOP, frame.getMaxX(), frame.getMinY());
        addCorner(path, frame.getMaxX() - corner, frame.getMaxY() - corner, corner, 0, frame.getMaxX(), frame.getMaxY());
        addCorner(path, frame.getMinX() + corner, frame.getMaxY() - corner, corner, QUARTER, frame.getMinX(), frame.getMaxY());
        addCorner(path, frame.getMinX() + corner, frame.getMinY() + corner, corner, 2 * QUARTER, frame.getMinX(), frame.getMinY());
        path.add(new Point2D.Double(frame.getCenterX(), frame.getMinY()));
        return path;
    }

    /** A sharp corner is its point, a rounded one the points of a quarter circle from the given angle. */
    private static void addCorner(List<Point2D.Double> path, double centerX, double centerY, double radius,
                                  double startAngle, double sharpX, double sharpY) {
        if (radius == 0) {
            path.add(new Point2D.Double(sharpX, sharpY));
            return;
        }
        for (int step = 0; step <= CORNER_STEPS; step++) {
            double angle = startAngle + QUARTER * step / CORNER_STEPS;
            path.add(new Point2D.Double(centerX + radius * Math.cos(angle), centerY + radius * Math.sin(angle)));
        }
    }

    /** The ellipse in the frame, cut into short straight parts. */
    public static List<Point2D.Double> ellipse(Rectangle2D frame) {
        List<Point2D.Double> path = new ArrayList<>();
        for (int step = 0; step <= ELLIPSE_STEPS; step++) {
            double angle = TOP + 2 * Math.PI * step / ELLIPSE_STEPS;
            path.add(new Point2D.Double(frame.getCenterX() + frame.getWidth() / 2 * Math.cos(angle),
                frame.getCenterY() + frame.getHeight() / 2 * Math.sin(angle)));
        }
        return path;
    }
}
