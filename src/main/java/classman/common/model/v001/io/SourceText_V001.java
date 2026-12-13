package classman.common.model.v001.io;

import classman.common.model.v001.AnchorModel_V001;
import classman.common.model.v001.AttachLineModel_V001;
import classman.common.model.v001.ChangeModel_V001;
import classman.common.model.v001.DiagramSettingsModel_V001;
import classman.common.model.v001.ElementStyleModel_V001;
import classman.common.model.v001.Multiplicity_V001;
import classman.common.model.v001.PositionModel_V001;
import classman.common.model.v001.TaggedValueModel_V001;
import classman.common.model.v001.TextChangeModel_V001;
import classman.common.model.v001.TextPlaceModel_V001;
import org.antlr.v4.runtime.Token;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** The elementary parts of a diagram source which all diagram kinds share: strings, words, IDs and change marks. */
public final class SourceText_V001 {
    private static final Pattern NAME = Pattern.compile("[\\p{L}_][\\p{L}\\p{N}_]*(?:[-/][\\p{L}\\p{N}_]+)*");
    private static final Pattern INTEGER = Pattern.compile("-?[0-9]+");

    private SourceText_V001() {
    }

    // ---- reading ----

    /** @return the text of an ID token, which has its eight hex characters in parentheses, without them; null for no token */
    public static String idText(Token elementId) {
        return elementId == null ? null : elementId.getText().substring(1, elementId.getText().length() - 1);
    }

    /** The text of a quoted string without the quotes, with its escapes resolved. */
    public static String unquote(String quotedString) {
        String body = quotedString.substring(1, quotedString.length() - 1);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (c != '\\') {
                text.append(c);
                continue;
            }
            i++;
            char escaped = body.charAt(i);
            if (escaped == 'n') {
                text.append('\n');
            } else if (escaped == 'u' && isUnicodeEscape(body, i)) {
                text.append((char) Integer.parseInt(body.substring(i + 1, i + 5), 16));
                i += 4;
            } else if (escaped == '"' || escaped == '\\') {
                text.append(escaped);
            } else {
                text.append('\\').append(escaped);
            }
        }
        return text.toString();
    }

    /** True if the u at the given index starts a unicode escape: four hex digits follow. */
    private static boolean isUnicodeEscape(String body, int indexOfU) {
        return indexOfU + 4 < body.length() && body.substring(indexOfU + 1, indexOfU + 5).matches("[0-9a-fA-F]{4}");
    }

    // ---- writing ----

    /** @return true if the text can be written without quotes as a name: letters, digits, '_', and '-' or '/' between them */
    public static boolean isPlainName(String text) {
        return NAME.matcher(text).matches();
    }

    /** A simple word as it is, anything else in quotes. */
    public static String word(String word) {
        return isPlainName(word) ? word : quoted(word);
    }

    /**
     * A string in double quotes with the escapes the grammar knows. A backtick is written as an escape too,
     * because a diagram source in a Specman model file must not contain one.
     */
    public static String quoted(String text) {
        StringBuilder quoted = new StringBuilder("\"");
        for (char c : text.replace("\r\n", "\n").toCharArray()) {
            switch (c) {
                case '"':
                    quoted.append("\\\"");
                    break;
                case '\\':
                    quoted.append("\\\\");
                    break;
                case '\n':
                case '\r':
                    quoted.append("\\n");
                    break;
                case '`':
                    quoted.append("\\u0060");
                    break;
                default:
                    quoted.append(c);
            }
        }
        return quoted.append('"').toString();
    }

    public static void appendId(StringBuilder out, String id) {
        if (id != null) {
            out.append(" (").append(id).append(')');
        }
    }

    /** Writes the settings { ... } of a diagram, one setting on each line, nothing if there are none.
     * @param indent the indentation of the elements of the diagram */
    public static void appendSettings(StringBuilder out, DiagramSettingsModel_V001 settings, String indent) {
        if (settings.isEmpty()) {
            return;
        }
        out.append(indent).append("settings {\n");
        if (settings.grid != null) {
            out.append(indent).append(indent).append("grid=").append(settings.grid).append('\n');
        }
        if (settings.zoom != null) {
            out.append(indent).append(indent).append("zoom=").append(settings.zoom).append('\n');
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

    /** Writes the parts of the style which are set, style(fill="#ffffff", font=Roboto), nothing if none is. */
    public static void appendStyle(StringBuilder out, ElementStyleModel_V001 style) {
        List<String> entries = new ArrayList<>();
        if (style.fill != null) {
            entries.add("fill=" + quoted(style.fill));
        }
        if (style.textColor != null) {
            entries.add("textcolor=" + quoted(style.textColor));
        }
        if (style.lineColor != null) {
            entries.add("linecolor=" + quoted(style.lineColor));
        }
        if (style.font != null) {
            entries.add("font=" + style.font.sourceName);
        }
        if (style.fontSize != null) {
            entries.add("fontsize=" + style.fontSize);
        }
        if (!entries.isEmpty()) {
            out.append(" style(").append(String.join(", ", entries)).append(')');
        }
    }

    public static void appendChange(StringBuilder out, ChangeModel_V001 change) {
        if (change != null) {
            out.append(" change(").append(change.type.keyword()).append(", ").append(word(change.changeSet)).append(')');
        }
    }

    public static void appendTextChange(StringBuilder out, TextChangeModel_V001 change) {
        if (change != null) {
            out.append(" was(").append(word(change.changeSet));
            if (change.backup != null) {
                out.append(", ").append(backupText(change.backup));
            }
            out.append(')');
        }
    }

    /** Writes a stereotype with the change mark of its text, its ID and its change mark, nothing if there is none. */
    public static void appendStereotype(StringBuilder out, String stereotype, TextChangeModel_V001 textChange,
                                        String id, ChangeModel_V001 elementChange) {
        if (stereotype != null) {
            out.append(" <<").append(stereotype).append(">>");
            appendTextChange(out, textChange);
            appendId(out, id);
            appendChange(out, elementChange);
        }
    }

    /** Writes the tagged values in braces, {A=1, B=2}, each with its marks, nothing if there are none. */
    public static void appendTaggedValues(StringBuilder out, List<TaggedValueModel_V001> taggedValues) {
        if (taggedValues.isEmpty()) {
            return;
        }
        out.append(" {");
        for (int i = 0; i < taggedValues.size(); i++) {
            if (i > 0) {
                out.append(", ");
            }
            appendTaggedValue(out, taggedValues.get(i));
        }
        out.append('}');
    }

    private static void appendTaggedValue(StringBuilder out, TaggedValueModel_V001 tag) {
        out.append(word(tag.key));
        if (tag.change == null) {
            appendTextChange(out, tag.keyChange);
        }
        out.append('=');
        if (tag.value != null && !tag.value.isEmpty()) {
            out.append(INTEGER.matcher(tag.value).matches() ? tag.value : word(tag.value));
        }
        if (tag.change != null) {
            appendChange(out, tag.change);
        }
        else {
            appendTextChange(out, tag.valueChange);
        }
    }

    /** Bare if it is a multiplicity or a simple word, else in quotes. */
    private static String backupText(String backup) {
        return Multiplicity_V001.isBare(backup) ? backup : word(backup);
    }
}
