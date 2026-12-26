package classman.diagram.classdiagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.Arrowheads;
import classman.diagram.common.render.DiagramStyle;
import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.classdiagram.model.v001.AssociationRelationModel_V001;
import classman.model.v001.shared.RelationEnd_V001;
import classman.model.v001.shared.RelationType_V001;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.classdiagram.render.ClassDiagramStyle.DIAMOND_HALF_WIDTH;
import static classman.diagram.classdiagram.render.ClassDiagramStyle.DIAMOND_LENGTH;
import static classman.diagram.classdiagram.render.ClassDiagramStyle.TRIANGLE_HALF_WIDTH;
import static classman.diagram.classdiagram.render.ClassDiagramStyle.TRIANGLE_LENGTH;
import static classman.diagram.common.render.DiagramStyle.WHITE;
import static classman.diagram.common.render.Arrowheads.along;

/** Draws the marks at the ends of a relation: diamond, arrowhead or triangle. */
public class RelationDecorator {

    /** @param lineColor the color of the marks: the usual stroke color, or the veiled one for a removed relation
     * @param triangleFill the color inside the triangle of an inheritance or implementation: white, or the strong color
     * of the change set which added or removed the relation */
    public List<AbstractSceneElement> decorations(AbstractRelationModel_V001 relation, List<Point2D.Double> path,
                                                  String lineColor, String triangleFill) {
        List<AbstractSceneElement> decorations = new ArrayList<>();
        Point2D.Double start = path.get(0);
        Point2D.Double end = path.get(path.size() - 1);
        double[] startDirection = directionAway(path, 0, 1);
        double[] endDirection = directionAway(path, path.size() - 1, -1);
        if (relation.type == RelationType_V001.AGGREGATION) {
            decorations.add(diamond(start, startDirection, WHITE, lineColor));
        } else if (relation.type == RelationType_V001.COMPOSITION) {
            decorations.add(diamond(start, startDirection, lineColor, lineColor));
        }
        if (relation.type == RelationType_V001.EXTENDS || relation.type == RelationType_V001.IMPLEMENTS) {
            decorations.add(triangle(end, endDirection, triangleFill, lineColor));
        } else if (relation.type == RelationType_V001.DEPENDENCY || hasArrow(relation, RelationEnd_V001.TO)) {
            decorations.add(Arrowheads.open(end, endDirection, lineColor));
        }
        if (hasArrow(relation, RelationEnd_V001.FROM)) {
            decorations.add(Arrowheads.open(start, startDirection, lineColor));
        }
        return decorations;
    }

    private boolean hasArrow(AbstractRelationModel_V001 relation, RelationEnd_V001 end) {
        return relation instanceof AssociationRelationModel_V001 association
            && (end == RelationEnd_V001.FROM ? association.fromArrow : association.toArrow);
    }

    /**
     * The unit vector from the point at the given index into the line, away from the box the line starts or ends at.
     * It looks at the next point which is not the same, so a doubled point doesn't spoil the direction.
     */
    private double[] directionAway(List<Point2D.Double> path, int index, int step) {
        Point2D.Double tip = path.get(index);
        for (int i = index + step; i >= 0 && i < path.size(); i += step) {
            double dx = path.get(i).x - tip.x;
            double dy = path.get(i).y - tip.y;
            double length = Math.hypot(dx, dy);
            if (length > 0) {
                return new double[]{dx / length, dy / length};
            }
        }
        return new double[]{0, 1};
    }

    private ScenePolygon diamond(Point2D.Double tip, double[] direction, String fill, String stroke) {
        double[] middle = along(tip, direction, DIAMOND_LENGTH / 2);
        double[] far = along(tip, direction, DIAMOND_LENGTH);
        double sideX = -direction[1] * DIAMOND_HALF_WIDTH;
        double sideY = direction[0] * DIAMOND_HALF_WIDTH;
        return new ScenePolygon(
            new double[]{tip.x, middle[0] + sideX, far[0], middle[0] - sideX},
            new double[]{tip.y, middle[1] + sideY, far[1], middle[1] - sideY}, fill, stroke);
    }

    private ScenePolygon triangle(Point2D.Double tip, double[] direction, String fill, String stroke) {
        double[] base = along(tip, direction, TRIANGLE_LENGTH);
        double sideX = -direction[1] * TRIANGLE_HALF_WIDTH;
        double sideY = direction[0] * TRIANGLE_HALF_WIDTH;
        return new ScenePolygon(
            new double[]{tip.x, base[0] + sideX, base[0] - sideX},
            new double[]{tip.y, base[1] + sideY, base[1] - sideY}, fill, stroke);
    }
}
