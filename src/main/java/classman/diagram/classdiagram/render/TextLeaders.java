package classman.diagram.classdiagram.render;

import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.classdiagram.model.v001.AssociationRelationModel_V001;
import classman.diagram.common.model.v001.TextPlaceModel_V001;
import classman.diagram.common.render.PathGeometry;
import classman.diagram.common.render.TextLeader;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The lines which join a text which the user has moved far from its line to the line, so that it is clear what the
 * text belongs to. The editor shows them while the relation is selected, they are no part of the diagram. */
public final class TextLeaders {
    private TextLeaders() {
    }

    /**
     * @param path the points of the line of the relation
     * @param textAreas where the texts of the relation are, by kind
     * @return for each text which stands more than {@link classman.diagram.common.render.DiagramStyle#TEXT_LEADER_DISTANCE}
     * away from the line a line from the point of the line which the place of the text belongs to to the closest point
     * of the text
     */
    public static List<Line2D.Double> of(AbstractRelationModel_V001 relation, List<? extends Point2D> path,
                                         Map<TextKind, Rectangle2D> textAreas) {
        List<Line2D.Double> leaders = new ArrayList<>();
        double length = PathGeometry.length(path);
        if (relation.labelPlace != null) {
            add(leaders, path, textAreas.get(TextKind.RELATION_LABEL), relation.labelPlace,
                relation.labelPlace.distanceAlong(length));
        }
        if (relation instanceof AssociationRelationModel_V001 association) {
            if (association.fromMultiplicityPlace != null) {
                add(leaders, path, textAreas.get(TextKind.FROM_MULTIPLICITY), association.fromMultiplicityPlace,
                    association.fromMultiplicityPlace.along);
            }
            if (association.toMultiplicityPlace != null) {
                add(leaders, path, textAreas.get(TextKind.TO_MULTIPLICITY), association.toMultiplicityPlace,
                    length - association.toMultiplicityPlace.along);
            }
        }
        return leaders;
    }

    private static void add(List<Line2D.Double> leaders, List<? extends Point2D> path, Rectangle2D area,
                            TextPlaceModel_V001 place, double distanceAlong) {
        Line2D.Double leader = TextLeader.of(path, area, place.across, distanceAlong);
        if (leader != null) {
            leaders.add(leader);
        }
    }
}
