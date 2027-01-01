package classman.diagram.common.model.v001.io;

import classman.diagram.common.model.v001.LinkModel_V001;

import static classman.model.v001.shared.io.SourceText_V001.appendChange;
import static classman.model.v001.shared.io.SourceText_V001.appendId;
import static classman.model.v001.shared.io.SourceText_V001.quoted;

/** How the links of {@code common.model.v001} are written in the source of every diagram form which has them. */
public final class LinkSourceText_V001 {
    private static final String KEYWORD = "link";

    private LinkSourceText_V001() {
    }

    /** Writes one line: the keyword, the ID and the change mark, the place, the stereotype, the URL and the name. */
    public static void appendLink(StringBuilder out, LinkModel_V001 link, String indent) {
        out.append(indent).append(KEYWORD);
        appendId(out, link.id);
        appendChange(out, link.change);
        out.append(" at(").append(link.x).append(", ").append(link.y).append(')');
        if (link.stereotype != null) {
            out.append(" <<").append(link.stereotype).append(">>");
        }
        out.append(' ').append(quoted(link.url));
        if (link.name != null) {
            out.append(' ').append(quoted(link.name));
        }
        out.append('\n');
    }
}
