package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.common.model.v001.AnchorModel_V001;
import classman.diagram.classdiagram.model.v001.AssociationRelationModel_V001;
import classman.diagram.common.model.v001.AttachLineModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.classdiagram.model.v001.RouteModel_V001;
import classman.diagram.common.model.v001.TextPlaceModel_V001;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lets an association, aggregation or composition run the other way: source and target change places, and everything
 * which belongs to an end or is measured from the start of the line goes with it, so the diagram looks the same.
 * The model is changed in place.
 */
public class RelationReverser_V001 {
    private static final int FULL_LENGTH_PERCENT = 100;

    /** @param routeLength the length of the line of the relation, which a label beyond the ends of the line needs: its
     * distance from the start is measured from the other end then */
    public void reverse(ClassDiagramModel_V001 model, AssociationRelationModel_V001 relation, double routeLength) {
        String formerSourceId = relation.fromId;
        relation.fromId = relation.toId;
        relation.toId = formerSourceId;
        reverseRoute(relation);
        reverseEnds(relation);
        relation.labelPlace = mirroredLabel(relation.labelPlace, routeLength);
        reverseAttachedLines(model, relation);
    }

    private void reverseRoute(AssociationRelationModel_V001 relation) {
        if (relation.route != null) {
            List<PositionModel_V001> waypoints = new ArrayList<>(relation.route.waypoints);
            Collections.reverse(waypoints);
            relation.route = new RouteModel_V001(relation.route.end, waypoints, relation.route.start);
        }
    }

    /** The multiplicities with their marks and places, and the arrowheads, belong to the ends. */
    private void reverseEnds(AssociationRelationModel_V001 relation) {
        String multiplicity = relation.fromMultiplicity;
        relation.fromMultiplicity = relation.toMultiplicity;
        relation.toMultiplicity = multiplicity;
        var multiplicityChange = relation.fromMultiplicityChange;
        relation.fromMultiplicityChange = relation.toMultiplicityChange;
        relation.toMultiplicityChange = multiplicityChange;
        TextPlaceModel_V001 place = mirroredMultiplicity(relation.fromMultiplicityPlace);
        relation.fromMultiplicityPlace = mirroredMultiplicity(relation.toMultiplicityPlace);
        relation.toMultiplicityPlace = place;
        boolean arrow = relation.fromArrow;
        relation.fromArrow = relation.toArrow;
        relation.toArrow = arrow;
    }

    /** The end of a line which is attached to a point of the relation is given in percent of its length from its start. */
    private void reverseAttachedLines(ClassDiagramModel_V001 model, AssociationRelationModel_V001 relation) {
        for (AttachLineModel_V001 attachLine : model.attachLines()) {
            AnchorModel_V001 end = attachLine.end;
            if (relation.id != null && relation.id.equals(attachLine.targetId) && end != null && end.isOnLine()) {
                attachLine.end = AnchorModel_V001.onLine(end.classId, FULL_LENGTH_PERCENT - end.offset);
            }
        }
    }

    /** The place of a label as seen from the other direction: left and right change sides. A place along the line
     * measured from its start is measured from the other end then, in percent or in units. */
    private static TextPlaceModel_V001 mirroredLabel(TextPlaceModel_V001 place, double routeLength) {
        if (place == null) {
            return null;
        }
        int along = place.isPercent ? FULL_LENGTH_PERCENT - place.along : (int) Math.round(routeLength - place.along);
        return new TextPlaceModel_V001(along, -place.across, place.isPercent);
    }

    /** The place of a multiplicity as seen from the other direction: left and right change sides. A distance from the
     * end where the multiplicity belongs stays, because the end goes with the multiplicity. */
    private static TextPlaceModel_V001 mirroredMultiplicity(TextPlaceModel_V001 place) {
        return place == null ? null : new TextPlaceModel_V001(place.along, -place.across, false);
    }
}
