package classman.diagram.sketchdiagram.model.v001;

import classman.diagram.common.model.v001.shape.OutlineModel_V001;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.model.v001.shared.StyleProperty_V001;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** A line or polyline from a start over its waypoints to its end. A closed line is a shape of its own, which can be
 * filled and which other lines can be glued to. */
public class LineModel_V001 extends AbstractDiagramElementModel_V001 {
    public static final Set<StyleProperty_V001> STYLE_PROPERTIES =
        EnumSet.of(StyleProperty_V001.FILL, StyleProperty_V001.LINE_COLOR);

    public LineEndModel_V001 start;
    /** The points between start and end, in absolute pixels of the diagram. */
    public final List<PositionModel_V001> waypoints = new ArrayList<>();
    public LineEndModel_V001 end;
    public Arrowhead_V001 startArrowhead = Arrowhead_V001.NONE;
    public Arrowhead_V001 endArrowhead = Arrowhead_V001.NONE;
    /** The size of the arrowhead at the start; without an arrowhead it is MEDIUM. */
    public ArrowSize_V001 startArrowSize = ArrowSize_V001.MEDIUM;
    public ArrowSize_V001 endArrowSize = ArrowSize_V001.MEDIUM;
    /** Never null, the standard line is one without any part set. */
    public OutlineModel_V001 outline = new OutlineModel_V001();

    public LineModel_V001(LineEndModel_V001 start, LineEndModel_V001 end) {
        this.start = start;
        this.end = end;
    }

    /** @return true if start and end are the same free point and there are at least two waypoints, which makes the
     * line a closed shape */
    public boolean isClosed() {
        return waypoints.size() >= 2 && start.isSameFreePoint(end);
    }

    /** Takes the size of an end which has no arrowhead back to MEDIUM, so that the source has one way to say it. */
    public void normalizeArrowSizes() {
        if (startArrowhead == Arrowhead_V001.NONE) {
            startArrowSize = ArrowSize_V001.MEDIUM;
        }
        if (endArrowhead == Arrowhead_V001.NONE) {
            endArrowSize = ArrowSize_V001.MEDIUM;
        }
    }

    @Override
    public Set<StyleProperty_V001> styleProperties() {
        return STYLE_PROPERTIES;
    }
}
