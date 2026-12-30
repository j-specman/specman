package classman.diagram.common.model.v001.io;

import classman.model.v001.shared.io.SourceText_V001;
import classman.diagram.common.model.v001.AnchorModel_V001;
import classman.diagram.common.model.v001.AttachLineModel_V001;
import classman.diagram.common.model.v001.DiagramSettingsModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.common.model.v001.TextPlaceModel_V001;

import java.util.List;
import java.util.Locale;

/** The parts of the text format which only the diagrams have, because they write the layout: settings, positions, widths,
 * labels and routes. The elementary parts are in {@link SourceText_V001}. */
public final class DiagramSourceText_V001 {
    /** The keys of the settings of a diagram: the grid and the zoom. */
    static final String GRID_KEY = "grid";
    static final String ZOOM_KEY = "zoom";

    private DiagramSourceText_V001() {
    }

    /** Writes the settings { ... } of a diagram, one setting on each line, nothing if there are none.
     * @param indent the indentation of the elements of the diagram */
    public static void appendSettings(StringBuilder out, DiagramSettingsModel_V001 settings, String indent) {
        if (settings.isEmpty()) {
            return;
        }
        out.append(indent).append("settings {\n");
        if (settings.grid != null) {
            out.append(indent).append(indent).append(GRID_KEY).append('=').append(settings.grid).append('\n');
        }
        if (settings.zoom != null) {
            out.append(indent).append(indent).append(ZOOM_KEY).append('=').append(settings.zoom).append('\n');
        }
        out.append(indent).append("}\n");
    }

    /** Writes ` at(x, y)` for a box with a place, nothing for one without. */
    public static void appendPosition(StringBuilder out, PositionModel_V001 position) {
        if (position != null) {
            out.append(" at(").append(position.x).append(", ").append(position.y).append(')');
        }
    }

    /** Writes ` at(40%, -12)` for a label or message text which the user has put somewhere next to its line, and
     * ` at(340, -12)`, the distance in units from its start, for one which stands beyond the ends of the line. Nothing
     * for one without a place. */
    public static void appendLabelPlace(StringBuilder out, TextPlaceModel_V001 place) {
        if (place != null) {
            out.append(" at(").append(place.along).append(place.isPercent ? "%" : "").append(", ").append(place.across)
                .append(')');
        }
    }

    /** Writes ` width=N` for a box with a width of its own, nothing for one without. */
    /** Appends the waypoints as (x, y), each with a blank in front. */
    public static void appendWaypoints(StringBuilder out, List<PositionModel_V001> waypoints) {
        for (PositionModel_V001 waypoint : waypoints) {
            out.append(" (").append(waypoint.x).append(", ").append(waypoint.y).append(')');
        }
    }

    /** @return the anchor as written in a route: id.side@offset, id.side@percent%, id.center, or id@percent% */
    public static String anchorText(AnchorModel_V001 anchor) {
        if (anchor.isOnLine()) {
            return anchor.classId + "@" + anchor.offset + "%";
        }
        if (anchor.center) {
            return anchor.classId + ".center";
        }
        String side = anchor.classId + "." + anchor.side.name().toLowerCase(Locale.ROOT) + "@" + anchor.offset;
        return anchor.percent ? side + "%" : side;
    }

    /** Appends the route of a dashed line, with a blank in front, if it has a fixed end or waypoints: route, the start
     * anchor, the waypoints, the end anchor. */
    public static void appendAttachRoute(StringBuilder out, AttachLineModel_V001 line) {
        if (line.start == null && line.waypoints.isEmpty() && line.end == null) {
            return;
        }
        out.append(" route");
        if (line.start != null) {
            out.append(' ').append(anchorText(line.start));
        }
        appendWaypoints(out, line.waypoints);
        if (line.end != null) {
            out.append(' ').append(anchorText(line.end));
        }
    }

    public static void appendWidth(StringBuilder out, Integer width) {
        if (width != null) {
            out.append(" width=").append(width);
        }
    }
}
