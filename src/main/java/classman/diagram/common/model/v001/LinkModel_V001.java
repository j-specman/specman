package classman.diagram.common.model.v001;

import java.util.Objects;

/**
 * Model of a link: an icon with a name below it, which leads somewhere else. The URL says where. A link to a diagram
 * of the document has the URL {@link LocalDiagramUrl_V001} and gets its name from it, any other link has a name of its
 * own. The stereotype gives the icon.
 */
public class LinkModel_V001 extends AbstractDiagramElementModel_V001 {
    /** The top left corner in the pixels of the diagram. */
    public int x;
    public int y;
    /** Never null or empty. */
    public String url;
    /** The name of the stereotype without the angle brackets, null if the link has none. */
    public String stereotype;
    /** The name of the link, null if it has none. A link to a diagram may have one too: as long as it is the name in the
     * URL, it follows the name of the diagram, else it stays as it is. */
    public String name;

    public LinkModel_V001(int x, int y, String url) {
        this.x = x;
        this.y = y;
        this.url = url;
    }

    /** @return the ID of the diagram which the link leads to, null for a link to anything else */
    public String targetDiagramId() {
        return LocalDiagramUrl_V001.isLocalDiagramUrl(url) ? LocalDiagramUrl_V001.parse(url).diagramId : null;
    }

    /** Gives the link the name which the user typed. A name which is empty, or is the name in the URL of a link to a
     * diagram, is no name of its own: the link shows the name of the diagram again, and follows it.
     * @return whether the name of the link is another one now */
    public boolean rename(String typed) {
        String text = typed.strip();
        if (name == null && text.equals(displayName())) {
            return false;
        }
        boolean isOwn = !text.isEmpty()
            && !(LocalDiagramUrl_V001.isLocalDiagramUrl(url) && text.equals(LocalDiagramUrl_V001.parse(url).name));
        String newName = isOwn ? text : null;
        boolean changed = !Objects.equals(name, newName);
        name = newName;
        return changed;
    }

    /** @return the text under the icon: the name of the link, else the name in the URL of a link to a diagram of the
     * document, else the URL */
    public String displayName() {
        if (name != null) {
            return name;
        }
        return LocalDiagramUrl_V001.isLocalDiagramUrl(url) ? LocalDiagramUrl_V001.parse(url).name : url;
    }
}
