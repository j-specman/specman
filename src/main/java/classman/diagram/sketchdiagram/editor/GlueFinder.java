package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.PathGeometry;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.render.LineLayout;
import classman.diagram.common.render.shape.ShapeLayout;
import classman.diagram.common.render.shape.ShapePaths;
import classman.diagram.sketchdiagram.render.SketchDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Tells what an end of a line which is dragged to a point is glued to. A free end is glued at the nearest percent of
 * the circumference of the topmost shape (box, ellipse, text field, link or closed line) which holds the point, if the point
 * is in the glue zone of the shape: a narrow band inside its border, beginning at half the tolerance from the border and
 * as wide as a handle. At the border, or outside, and deeper inside, it stays free, so a line can point at a shape
 * without being connected and lie on a big background box. An end which is glued to a shape slides along its border as
 * long as the point is closer to the border than the tolerance, on either side, or in the zone; elsewhere it is
 * free. The line itself, shapes which a change set removed, and, for a line without waypoints, the shape its other end
 * is glued to, are no targets. */
final class GlueFinder {
    /** The border band in which an end stays free, as a part of the tolerance. */
    private static final double BORDER_BAND = 0.5;
    private static final int HANDLE_WIDTH_NUMERATOR = 4;
    private static final int HANDLE_WIDTH_DENOMINATOR = 3;

    private final SketchDiagramModel_V001 model;
    private final LineModel_V001 line;
    private final AbstractElementModel_V001 otherEndsShape;
    private final Map<AbstractElementModel_V001, List<Point2D.Double>> borders = new IdentityHashMap<>();

    /** @param isStart true if the end which is dragged is the start of the line */
    GlueFinder(SketchDiagramModel_V001 model, SketchDiagramLayout layout, LineModel_V001 line, boolean isStart) {
        this.model = model;
        this.line = line;
        for (ShapeLayout shape : layout.shapes) {
            borders.put(shape.shape, ShapePaths.of(shape));
        }
        for (LinkArea link : layout.links) {
            borders.put(link.link, link.outline());
        }
        for (LineLayout closed : layout.lines) {
            if (closed.line.isClosed()) {
                borders.put(closed.line, closed.path);
            }
        }
        this.otherEndsShape = line.waypoints.isEmpty() ? targetOf(isStart ? line.end : line.start) : null;
    }

    /** @return the shape, link or closed line the end is glued to, null if it is free */
    AbstractElementModel_V001 targetOf(LineEndModel_V001 end) {
        if (!end.isGlued()) {
            return null;
        }
        for (AbstractElementModel_V001 element : model.allElements()) {
            if (end.shapeId.equals(element.id)) {
                return element;
            }
        }
        return null;
    }

    /** @param held the shape the end is glued to now, null if it is free
     * @param tolerance the tolerance of a handle, in units of the diagram, which sets the width of the zones */
    GlueSpot spotAt(Point2D point, double tolerance, AbstractElementModel_V001 held) {
        if (held != null && isTarget(held)) {
            GlueSpot onHeld = slidingOn(held, point, tolerance);
            if (onHeld.isGlued()) {
                return onHeld;
            }
        }
        return enteringZoneAt(point, tolerance);
    }

    private boolean isTarget(AbstractElementModel_V001 element) {
        return borders.containsKey(element) && element != line && element != otherEndsShape && !element.isRemoved();
    }

    /** @return the spot on the held shape while the point is near its border on either side, or in its zone */
    private GlueSpot slidingOn(AbstractElementModel_V001 held, Point2D point, double tolerance) {
        List<Point2D.Double> border = borders.get(held);
        double distance = distanceToBorder(border, point);
        boolean isNear = distance <= tolerance;
        boolean isInZone = areaOf(border).contains(point) && distance <= zoneEnd(tolerance);
        return isNear || isInZone ? GlueSpot.at(held, percentOf(border, point)) : GlueSpot.FREE;
    }

    /** The topmost shape which holds the point decides: the point is either in its zone or the end stays free, a shape
     * below it is hidden. */
    private GlueSpot enteringZoneAt(Point2D point, double tolerance) {
        List<AbstractElementModel_V001> all = model.allElements();
        for (int index = all.size() - 1; index >= 0; index--) {
            AbstractElementModel_V001 element = all.get(index);
            List<Point2D.Double> border = borders.get(element);
            if (!isTarget(element) || !areaOf(border).contains(point)) {
                continue;
            }
            double distance = distanceToBorder(border, point);
            boolean isInZone = distance > tolerance * BORDER_BAND && distance <= zoneEnd(tolerance);
            return isInZone ? GlueSpot.at(element, percentOf(border, point)) : GlueSpot.FREE;
        }
        return GlueSpot.FREE;
    }

    /** @return how far inside the border the zone reaches: the border band plus the width of a handle, which is 4/3 of
     * its tolerance */
    private static double zoneEnd(double tolerance) {
        return tolerance * BORDER_BAND + tolerance * HANDLE_WIDTH_NUMERATOR / HANDLE_WIDTH_DENOMINATOR;
    }

    /** @return the percent of the circumference of the target which is nearest to the point, a whole number */
    int percentOf(AbstractElementModel_V001 target, Point2D point) {
        return percentOf(borders.get(target), point);
    }

    private int percentOf(List<Point2D.Double> border, Point2D point) {
        return (int) Math.round(PathGeometry.percentNear(border, point));
    }

    private double distanceToBorder(List<Point2D.Double> border, Point2D point) {
        double nearest = Double.MAX_VALUE;
        for (int index = 1; index < border.size(); index++) {
            nearest = Math.min(nearest, Line2D.ptSegDist(border.get(index - 1).x, border.get(index - 1).y,
                border.get(index).x, border.get(index).y, point.getX(), point.getY()));
        }
        return nearest;
    }

    private Path2D.Double areaOf(List<Point2D.Double> border) {
        Path2D.Double area = new Path2D.Double();
        area.moveTo(border.get(0).x, border.get(0).y);
        for (Point2D.Double point : border) {
            area.lineTo(point.x, point.y);
        }
        area.closePath();
        return area;
    }
}
