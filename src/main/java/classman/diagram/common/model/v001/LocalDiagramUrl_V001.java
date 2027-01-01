package classman.diagram.common.model.v001;

import java.util.regex.Pattern;

/**
 * The URL of a link to a diagram of the document it stands in: {@code classman://#0a1b2c3d,Name}. The file part is
 * empty, which means this document; with a file it is the form of the Specman link {@code classman://alias#id,name}.
 * The ID has eight hex characters. The name is everything behind the first comma and may contain commas. It is the
 * copy of the name of the diagram which the link leads to. It is written with the escapes of the Specman link, so that
 * the URL has no line break and no backtick, which can't stand in the text of a diagram.
 */
public final class LocalDiagramUrl_V001 {
    public static final String PREFIX = "classman://#";
    private static final String SEPARATOR = ",";
    private static final Pattern ID = Pattern.compile("[0-9a-f]{8}");
    private static final int ID_LENGTH = 8;
    private static final String PERCENT = "%";
    private static final String BACKTICK = "`";
    private static final String LINE_FEED = "\n";
    private static final String CARRIAGE_RETURN = "\r";
    private static final String ESCAPED_PERCENT = "%25";
    private static final String ESCAPED_BACKTICK = "%60";
    private static final String ESCAPED_LINE_FEED = "%0A";
    private static final String ESCAPED_CARRIAGE_RETURN = "%0D";

    /** The ID of the diagram without parentheses. */
    public final String diagramId;
    /** The name of the diagram, empty if the URL has none. */
    public final String name;

    public LocalDiagramUrl_V001(String diagramId, String name) {
        this.diagramId = diagramId;
        this.name = name;
    }

    /** @return true if the URL is the one of a link to a diagram of this document, judging by its start */
    public static boolean isLocalDiagramUrl(String url) {
        return url.startsWith(PREFIX);
    }

    /** @throws IllegalArgumentException if the URL doesn't start with the ID of a diagram behind {@value #PREFIX} */
    public static LocalDiagramUrl_V001 parse(String url) {
        if (!isLocalDiagramUrl(url)) {
            throw new IllegalArgumentException("A link to a diagram of this document starts with " + PREFIX + ": " + url);
        }
        String fragment = url.substring(PREFIX.length());
        String id = fragment.length() < ID_LENGTH ? fragment : fragment.substring(0, ID_LENGTH);
        boolean isIdFollowedByName = fragment.length() == ID_LENGTH || fragment.startsWith(SEPARATOR, ID_LENGTH);
        if (!ID.matcher(id).matches() || !isIdFollowedByName) {
            throw new IllegalArgumentException("A link to a diagram of this document has the ID of the diagram, 8 hex"
                + " characters, behind " + PREFIX + ", like " + PREFIX + "0a1b2c3d,Name: " + url);
        }
        String escapedName = fragment.length() == ID_LENGTH ? "" : fragment.substring(ID_LENGTH + SEPARATOR.length());
        return new LocalDiagramUrl_V001(id, unescape(escapedName.strip()));
    }

    /** @return the URL; without a name it has no comma */
    public String url() {
        return name.isEmpty() ? PREFIX + diagramId : PREFIX + diagramId + SEPARATOR + escape(name);
    }

    private static String escape(String name) {
        return name.replace(PERCENT, ESCAPED_PERCENT)
            .replace(BACKTICK, ESCAPED_BACKTICK)
            .replace(LINE_FEED, ESCAPED_LINE_FEED)
            .replace(CARRIAGE_RETURN, ESCAPED_CARRIAGE_RETURN);
    }

    private static String unescape(String name) {
        return name.replace(ESCAPED_BACKTICK, BACKTICK)
            .replace(ESCAPED_LINE_FEED, LINE_FEED)
            .replace(ESCAPED_CARRIAGE_RETURN, CARRIAGE_RETURN)
            .replace(ESCAPED_PERCENT, PERCENT);
    }
}
