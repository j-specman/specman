package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.BoxGeometry;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.IconModel_V001;
import classman.diagram.common.model.v001.shape.EllipseModel_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.render.LineLayout;
import classman.diagram.common.render.shape.ShapeLayout;
import classman.diagram.sketchdiagram.render.SketchDiagramLayout;

import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Finds the elements of a laid out sketch with the mouse, and tells where they are. */
final class SketchHits {
    private final SketchDiagramModel_V001 model;
    private final Map<AbstractElementModel_V001, ShapeLayout> shapes = new IdentityHashMap<>();
    private final Map<AbstractElementModel_V001, LineLayout> lines = new IdentityHashMap<>();
    private final Map<AbstractElementModel_V001, LinkArea> links = new IdentityHashMap<>();

    SketchHits(SketchDiagramModel_V001 model, SketchDiagramLayout layout) {
        this.model = model;
        for (ShapeLayout shape : layout.shapes) {
            shapes.put(shape.shape, shape);
        }
        for (LineLayout line : layout.lines) {
            lines.put(line.line, line);
        }
        for (LinkArea link : layout.links) {
            links.put(link.link, link);
        }
    }

    /** @return the topmost box, ellipse or text field at the point, also one inside a group, null if there is none; an icon
     * has no text, so it is none of these */
    AbstractShapeModel_V001 shapeAt(Point2D at) {
        List<AbstractElementModel_V001> all = model.allElements();
        for (int index = all.size() - 1; index >= 0; index--) {
            AbstractElementModel_V001 element = all.get(index);
            if (shapes.containsKey(element) && !(element instanceof IconModel_V001) && isHit(element, at, 0)) {
                return shapes.get(element).shape;
            }
        }
        return null;
    }

    /** @return the topmost box, ellipse, text field or line at the point, also inside a group, null if there is none
     * @param tolerance how far from the path of a line the point may be to hit it */
    AbstractElementModel_V001 leafAt(Point2D at, double tolerance) {
        List<AbstractElementModel_V001> all = model.allElements();
        for (int index = all.size() - 1; index >= 0; index--) {
            if (isHit(all.get(index), at, tolerance)) {
                return all.get(index);
            }
        }
        return null;
    }

    /** @return where the link is drawn, null for anything else */
    LinkArea areaOf(LinkModel_V001 link) {
        return links.get(link);
    }

    /** @return the layout of the shape, null for anything else */
    ShapeLayout layoutOf(AbstractElementModel_V001 shape) {
        return shapes.get(shape);
    }

    private boolean isHit(AbstractElementModel_V001 element, Point2D at, double tolerance) {
        ShapeLayout shape = shapes.get(element);
        if (shape != null) {
            Rectangle2D frame = shape.frame;
            return element instanceof EllipseModel_V001 ? new Ellipse2D.Double(frame.getX(), frame.getY(),
                frame.getWidth(), frame.getHeight()).contains(at) : frame.contains(at);
        }
        LinkArea link = links.get(element);
        if (link != null) {
            return link.frame.contains(at);
        }
        LineLayout line = lines.get(element);
        return line != null && isOnLine(line, at, tolerance);
    }

    private boolean isOnLine(LineLayout layout, Point2D at, double tolerance) {
        List<Point2D.Double> path = layout.path;
        for (int index = 1; index < path.size(); index++) {
            if (Line2D.ptSegDist(path.get(index - 1).x, path.get(index - 1).y, path.get(index).x, path.get(index).y,
                at.getX(), at.getY()) <= tolerance) {
                return true;
            }
        }
        return layout.line.isClosed() && areaOf(path).contains(at);
    }

    private Path2D.Double areaOf(List<Point2D.Double> path) {
        Path2D.Double area = new Path2D.Double();
        area.moveTo(path.get(0).x, path.get(0).y);
        for (Point2D.Double point : path) {
            area.lineTo(point.x, point.y);
        }
        area.closePath();
        return area;
    }

    /** @return the points of the path of a line as it is drawn: start, waypoints, end; empty for anything else */
    List<Point2D.Double> pathOf(AbstractElementModel_V001 element) {
        LineLayout line = lines.get(element);
        return line == null ? List.of() : line.path;
    }

    /** @return the elements of the top level which lie completely inside the area, in the order of the source */
    List<AbstractElementModel_V001> elementsWithin(Rectangle2D area) {
        List<AbstractElementModel_V001> inside = new ArrayList<>();
        for (AbstractElementModel_V001 element : model.elements) {
            Rectangle2D bounds = boundsOf(element);
            if (bounds != null && area.contains(bounds.getMinX(), bounds.getMinY())
                && area.contains(bounds.getMaxX(), bounds.getMaxY())) {
                inside.add(element);
            }
        }
        return inside;
    }

    /** @return the smallest rectangle around the element as it is drawn, around all its members for a group, null for
     * a group without members */
    Rectangle2D.Double boundsOf(AbstractElementModel_V001 element) {
        ShapeLayout shape = shapes.get(element);
        if (shape != null) {
            return shape.frame;
        }
        LinkArea link = links.get(element);
        if (link != null) {
            return link.frame;
        }
        LineLayout line = lines.get(element);
        if (line != null) {
            return boundsOf(line.path);
        }
        Rectangle2D.Double union = null;
        if (element instanceof GroupModel_V001 group) {
            for (AbstractElementModel_V001 member : group.members) {
                union = BoxGeometry.union(union, boundsOf(member));
            }
        }
        return union;
    }

    private Rectangle2D.Double boundsOf(List<Point2D.Double> path) {
        Rectangle2D.Double bounds = new Rectangle2D.Double(path.get(0).x, path.get(0).y, 0, 0);
        for (Point2D.Double point : path) {
            bounds.add(point);
        }
        return bounds;
    }
}
