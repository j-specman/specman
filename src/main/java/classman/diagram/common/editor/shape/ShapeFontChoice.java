package classman.diagram.common.editor.shape;

/** The state of the check boxes for bold and italic in the style dialog of shapes, which the preview reads. null means
 * the user has not touched the box. */
public final class ShapeFontChoice {
    public Boolean bold;
    public Boolean italic;

    public boolean boldOr(boolean fallback) {
        return bold != null ? bold : fallback;
    }

    public boolean italicOr(boolean fallback) {
        return italic != null ? italic : fallback;
    }
}
