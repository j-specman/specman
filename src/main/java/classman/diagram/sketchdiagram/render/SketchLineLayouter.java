package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.shape.ShapeOutlines;
import classman.model.v001.shared.ChangeModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.Arrowheads;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.LineMarks;
import classman.diagram.common.render.PathGeometry;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.common.render.StyleColors;
import classman.diagram.sketchdiagram.model.v001.ArrowSize_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import static classman.diagram.common.render.DiagramStyle.FRAME_STROKE_WIDTH;
import static classman.diagram.common.render.DiagramStyle.STROKE;
import static classman.diagram.common.render.DiagramStyle.VEILED_LINE;

/**
 * Lays out lines: the path from the start over the waypoints to the end, with arrowheads, as a closed filled shape if it
 * is closed. A glued end stands at the border of its shape. An added or removed line gets a band in the color of its
 * change set, a removed one is veiled and has a cross.
 */
public class SketchLineLayouter {
    private final ChangePalette palette;

    public SketchLineLayouter(ChangeColors changeColors) {
        this.palette = new ChangePalette(changeColors);
    }

    /** @param targets the shapes which the ends of the line can be glued to, by their IDs; a closed line has no glued
     * ends, so it needs none */
    public LineLayout layout(LineModel_V001 line, Map<String, PerimeterAttachTarget> targets) {
        List<Point2D.Double> path = pathOf(line, targets);
        boolean isRemoved = line.isRemoved();
        StyleColors colors = new StyleColors(line.style.fill, line.style.lineColor, null, null, STROKE, VEILED_LINE);
        List<AbstractSceneElement> below = new ArrayList<>();
        if (line.change != null) {
            below.add(markBelow(line, path, palette.strong(line.change.changeSet)));
        }
        List<AbstractSceneElement> drawn = new ArrayList<>();
        drawn.add(line.isClosed() ? polygon(line, path, colors, isRemoved) : polyline(line, path, colors, isRemoved));
        if (!line.isClosed()) {
            drawn.addAll(arrowheads(line, path, colors.line(isRemoved)));
        }
        List<AbstractSceneElement> elements = new ArrayList<>(ShapeOutlines.looked(line.id, line.outline, drawn));
        if (isRemoved) {
            elements.addAll(LineMarks.cross(PathGeometry.quarterPoint(path)));
        }
        return new LineLayout(line, path, below, elements);
    }

    private AbstractSceneElement markBelow(LineModel_V001 line, List<Point2D.Double> path, String strongColor) {
        if (!line.isClosed()) {
            return LineMarks.thickLine(path, strongColor);
        }
        return polygonOf(path, null, strongColor, FRAME_STROKE_WIDTH).keepingVisible();
    }

    private ScenePolyline polyline(LineModel_V001 line, List<Point2D.Double> path, StyleColors colors,
                                   boolean isRemoved) {
        return new ScenePolyline(xsOf(path), ysOf(path), ShapeOutlines.patternOf(line.outline), colors.line(isRemoved),
            ShapeOutlines.widthOf(line.outline));
    }

    private ScenePolygon polygon(LineModel_V001 line, List<Point2D.Double> path, StyleColors colors,
                                 boolean isRemoved) {
        return polygonOf(path, colors.fill(isRemoved), colors.line(isRemoved), ShapeOutlines.widthOf(line.outline))
            .withPattern(ShapeOutlines.patternOf(line.outline));
    }

    /** The polygon of a closed path, whose last point is the first one again. */
    private ScenePolygon polygonOf(List<Point2D.Double> path, String fill, String stroke, double width) {
        List<Point2D.Double> corners = path.subList(0, path.size() - 1);
        return new ScenePolygon(xsOf(corners), ysOf(corners), fill, stroke, width);
    }

    private List<AbstractSceneElement> arrowheads(LineModel_V001 line, List<Point2D.Double> path, String color) {
        List<AbstractSceneElement> arrowheads = new ArrayList<>();
        double width = ShapeOutlines.widthOf(line.outline);
        int last = path.size() - 1;
        if (path.get(0).distance(path.get(1)) > 0) {
            addArrowhead(arrowheads, line.startArrowhead, line.startArrowSize, path.get(0), path.get(1), color, width);
        }
        if (path.get(last).distance(path.get(last - 1)) > 0) {
            addArrowhead(arrowheads, line.endArrowhead, line.endArrowSize, path.get(last), path.get(last - 1), color, width);
        }
        return arrowheads;
    }

    /** Adds the arrowhead which stands at the tip of a line which comes from the neighbor, if there is one. */
    private void addArrowhead(List<AbstractSceneElement> arrowheads, Arrowhead_V001 kind, ArrowSize_V001 size,
                              Point2D.Double tip, Point2D.Double neighbor, String color, double width) {
        double[] direction = direction(tip, neighbor);
        double scale = size.scale;
        switch (kind) {
            case OPEN -> arrowheads.add(Arrowheads.open(tip, direction, color, scale).withStrokeWidth(width));
            case FILLED -> arrowheads.add(Arrowheads.filled(tip, direction, color, scale).withStrokeWidth(width));
            case HOLLOW -> arrowheads.add(Arrowheads.hollow(tip, direction, color, scale).withStrokeWidth(width));
            case NONE -> { }
        }
    }

    /** @return the unit vector from the first point to the second, which must not be the same */
    private double[] direction(Point2D.Double from, Point2D.Double to) {
        double length = from.distance(to);
        return new double[] {(to.x - from.x) / length, (to.y - from.y) / length};
    }

    // ---- the path ----

    private List<Point2D.Double> pathOf(LineModel_V001 line, Map<String, PerimeterAttachTarget> targets) {
        List<Point2D.Double> inner = new ArrayList<>();
        for (PositionModel_V001 waypoint : line.waypoints) {
            inner.add(new Point2D.Double(waypoint.x, waypoint.y));
        }
        Point2D.Double afterStart = inner.isEmpty() ? reference(line.end, targets) : inner.get(0);
        Point2D.Double beforeEnd = inner.isEmpty() ? reference(line.start, targets) : inner.get(inner.size() - 1);
        List<Point2D.Double> path = new ArrayList<>();
        path.add(resolved(line.start, afterStart, targets));
        path.addAll(inner);
        path.add(resolved(line.end, beforeEnd, targets));
        return path;
    }

    /** @return where the end stands, if its line comes from the given point: an end glued to the middle of a shape stands
     * at the border on the way from that point to the middle */
    private Point2D.Double resolved(LineEndModel_V001 end, Point2D.Double neighbor,
                                    Map<String, PerimeterAttachTarget> targets) {
        if (!end.isGlued()) {
            return new Point2D.Double(end.x, end.y);
        }
        PerimeterAttachTarget target = targets.get(end.shapeId);
        return end.percent == null ? target.endFacing(neighbor) : target.pointAlong(end.percent);
    }

    /** @return the point which the other end of the line faces: where the end is, or the middle of its shape */
    private Point2D.Double reference(LineEndModel_V001 end, Map<String, PerimeterAttachTarget> targets) {
        if (!end.isGlued()) {
            return new Point2D.Double(end.x, end.y);
        }
        PerimeterAttachTarget target = targets.get(end.shapeId);
        return end.percent == null ? target.center() : target.pointAlong(end.percent);
    }

    private double[] xsOf(List<Point2D.Double> points) {
        return points.stream().mapToDouble(point -> point.x).toArray();
    }

    private double[] ysOf(List<Point2D.Double> points) {
        return points.stream().mapToDouble(point -> point.y).toArray();
    }
}
