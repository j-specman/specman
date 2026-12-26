package classman.diagram.sequencediagram.render;

import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.AttachLineLayouter;
import classman.diagram.common.render.AttachLineMarkLayouter;
import classman.diagram.common.render.AttachTarget;
import classman.diagram.common.render.BoxGeometry;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.ScenePolyline;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Lays out the dashed lines from the notes to the lifelines, messages and fragments they are about, over their waypoints and
 * from and to their fixed ends, with the marks of their changes. */
class AnchorLineLayouter {
    private final AttachLineLayouter lineLayouter = new AttachLineLayouter();
    private final AttachLineMarkLayouter markLayouter;

    AnchorLineLayouter(ChangePalette palette) {
        this.markLayouter = new AttachLineMarkLayouter(palette);
    }

    /** @throws IllegalArgumentException if a line starts at an ID which no note has, or leads to an ID which no
     * lifeline, message, activation or fragment has */
    PlacedAnchorLines layout(List<AnchorLineModel_V001> lines, List<NoteArea> notes, List<LifelineArea> lifelines,
                             List<MessageArea> messages, List<ActivationArea> activations,
                             List<FragmentArea> fragments) {
        List<AbstractSceneElement> elements = new ArrayList<>();
        List<AnchorLineArea> areas = new ArrayList<>();
        Rectangle2D.Double covered = null;
        for (AnchorLineModel_V001 anchorLine : lines) {
            NoteArea note = noteWithId(notes, anchorLine.startId);
            ScenePolyline line = lineLayouter.layout(note.frame,
                targetWithId(anchorLine.targetId, lifelines, messages, activations, fragments),
                waypointsOf(anchorLine), anchorLine.start, anchorLine.end, markLayouter.lineColor(anchorLine));
            elements.addAll(markLayouter.underlay(anchorLine, line));
            elements.add(line);
            elements.addAll(markLayouter.overlay(anchorLine, line));
            areas.add(new AnchorLineArea(anchorLine, line));
            covered = BoxGeometry.union(covered, line.bounds());
        }
        return new PlacedAnchorLines(elements, areas, covered);
    }

    private List<Point2D.Double> waypointsOf(AnchorLineModel_V001 anchorLine) {
        List<Point2D.Double> waypoints = new ArrayList<>();
        for (PositionModel_V001 waypoint : anchorLine.waypoints) {
            waypoints.add(new Point2D.Double(waypoint.x, waypoint.y));
        }
        return waypoints;
    }

    private NoteArea noteWithId(List<NoteArea> notes, String id) {
        for (NoteArea note : notes) {
            if (id.equals(note.note.id)) {
                return note;
            }
        }
        throw new IllegalArgumentException("The diagram has no note with the ID " + id + ", an anchor line starts at it");
    }

    private AttachTarget targetWithId(String id, List<LifelineArea> lifelines, List<MessageArea> messages,
                                      List<ActivationArea> activations, List<FragmentArea> fragments) {
        AttachTarget target = AttachTargets.find(id, lifelines, messages, activations, fragments);
        if (target == null) {
            throw new IllegalArgumentException("The diagram has no lifeline, message, activation or fragment with the ID "
                + id + ", an anchor line leads to it");
        }
        return target;
    }
}
