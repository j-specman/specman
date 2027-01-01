package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;

import java.util.ArrayList;
import java.util.List;

/** Moves elements of a sketch in the model. */
final class SketchMover {

    /** Moves the element, and the members of a group with it. A line moves its free ends and its waypoints: an end which
     * is glued stays glued, it follows its shape. */
    void translate(AbstractElementModel_V001 element, int dx, int dy) {
        if (element instanceof AbstractShapeModel_V001 shape) {
            shape.x += dx;
            shape.y += dy;
        }
        else if (element instanceof LinkModel_V001 link) {
            link.x += dx;
            link.y += dy;
        }
        else if (element instanceof LineModel_V001 line) {
            translateLine(line, dx, dy);
        }
        else if (element instanceof GroupModel_V001 group) {
            for (AbstractElementModel_V001 member : group.members) {
                translate(member, dx, dy);
            }
        }
    }

    private void translateLine(LineModel_V001 line, int dx, int dy) {
        line.start = translated(line.start, dx, dy);
        line.end = translated(line.end, dx, dy);
        List<PositionModel_V001> moved = new ArrayList<>();
        for (PositionModel_V001 waypoint : line.waypoints) {
            moved.add(new PositionModel_V001(waypoint.x + dx, waypoint.y + dy));
        }
        line.waypoints.clear();
        line.waypoints.addAll(moved);
    }

    private LineEndModel_V001 translated(LineEndModel_V001 end, int dx, int dy) {
        return end.isGlued() ? end : LineEndModel_V001.free(end.x + dx, end.y + dy);
    }
}
