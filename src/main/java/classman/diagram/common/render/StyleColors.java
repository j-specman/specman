package classman.diagram.common.render;

import static classman.diagram.common.render.DiagramStyle.VEIL_SHARE;
import static classman.diagram.common.render.DiagramStyle.WHITE;

/** The colors of an element from its own colors, falling back to the standard ones of its kind, and the veiled variants
 * of an element which a change set has removed. An own color is veiled by mixing it with white, a standard one has a
 * veiled color of its own. */
public final class StyleColors {
    private final String ownFill;
    private final String ownLine;
    private final String ownText;
    private final String standardFill;
    private final String standardLine;
    private final String veiledStandardLine;

    /** @param ownFill the background the element has itself, null for none
     * @param ownLine the line color the element has itself, null for none
     * @param ownText the text color the element has itself, null for none
     * @param standardFill null for an element without a background
     * @param veiledStandardLine the line color of a removed element which has no line color of its own */
    public StyleColors(String ownFill, String ownLine, String ownText, String standardFill, String standardLine,
                       String veiledStandardLine) {
        this.ownFill = ownFill;
        this.ownLine = ownLine;
        this.ownText = ownText;
        this.standardFill = standardFill;
        this.standardLine = standardLine;
        this.veiledStandardLine = veiledStandardLine;
    }

    /** @return the background, null if the element has none */
    public String fill(boolean isRemoved) {
        String fill = ownFill != null ? ownFill : standardFill;
        return isRemoved && fill != null ? veiled(fill) : fill;
    }

    public String line(boolean isRemoved) {
        if (!isRemoved) {
            return ownLine != null ? ownLine : standardLine;
        }
        return ownLine != null ? veiled(ownLine) : veiledStandardLine;
    }

    /** @return the color of a text, null for the default one
     * @param veiledStandardText the color of the text of a removed element which has no text color of its own */
    public String text(boolean isRemoved, String veiledStandardText) {
        if (!isRemoved) {
            return ownText;
        }
        return ownText != null ? veiled(ownText) : veiledStandardText;
    }

    /** @return the color of a text of a removed element which lies on the strong color of its change set, where a veil
     * would hardly show: the own text color as it is, or the given one
     * @param standardMarkedText the color without a text color of its own */
    public String markedText(boolean isRemoved, String standardMarkedText) {
        if (!isRemoved) {
            return ownText;
        }
        return ownText != null ? ownText : standardMarkedText;
    }

    private static String veiled(String color) {
        return ColorMix.blend(color, WHITE, VEIL_SHARE);
    }
}
