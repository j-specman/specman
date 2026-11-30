package classman.common.model.v001;

/**
 * Where the user has put the label or a multiplicity of a relation, or the text of a message, relative to its line so
 * that the text follows the line when the line moves. It says where the middle of the text stands.
 */
public class TextPlaceModel_V001 {
    /** For a label or the text of a message the percent of the length of the line from its start, for a multiplicity
     * the distance along the route from the end where the multiplicity belongs. */
    public final int along;
    /** The distance from the line, to its left seen from the start to the end of the line if it is positive, to its
     * right if it is negative. */
    public final int across;

    public TextPlaceModel_V001(int along, int across) {
        this.along = along;
        this.across = across;
    }
}
