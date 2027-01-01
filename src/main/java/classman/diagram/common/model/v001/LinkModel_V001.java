package classman.diagram.common.model.v001;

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

    /** @return the text under the icon: the name of the link, else the name in the URL of a link to a diagram of the
     * document, else the URL */
    public String displayName() {
        if (name != null) {
            return name;
        }
        return LocalDiagramUrl_V001.isLocalDiagramUrl(url) ? LocalDiagramUrl_V001.parse(url).name : url;
    }
}
