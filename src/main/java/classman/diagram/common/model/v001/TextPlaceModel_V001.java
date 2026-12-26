package classman.diagram.common.model.v001;

/**
 * Where the user has put the label or a multiplicity of a relation, or the text of a message, relative to its line so
 * that the text follows the line when the line moves. It says where the middle of the text stands.
 */
public class TextPlaceModel_V001 {
    /** For a label or the text of a message the percent of the length of the line from its start, as long as
     * {@link #isPercent}; else the distance in units from its start, negative before the start and more than the
     * length beyond the end. For a multiplicity the distance along the route from the end where the multiplicity
     * belongs. */
    public final int along;
    /** The distance from the line, to its left seen from the start to the end of the line if it is positive, to its
     * right if it is negative. Beyond the ends of the line it is the distance from the extension of the first or last
     * part. */
    public final int across;
    /** True if {@link #along} is a percent of the length of the line. Only a label or the text of a message has a
     * place in percent, and only as long as it stands next to the line: where the user puts it beyond its ends, its
     * place is in units. */
    public final boolean isPercent;

    public TextPlaceModel_V001(int along, int across, boolean isPercent) {
        this.along = along;
        this.across = across;
        this.isPercent = isPercent;
    }

    /** @return the distance from the start of the line of the place of a label or message text, which is not limited to
     * the line
     * @param lineLength the length of the line */
    public double distanceAlong(double lineLength) {
        return isPercent ? lineLength * along / 100 : along;
    }
}
