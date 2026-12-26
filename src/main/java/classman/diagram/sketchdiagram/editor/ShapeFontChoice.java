package classman.diagram.sketchdiagram.editor;

/** The state of the check boxes for bold and italic in the style dialog of shapes, which the preview reads. null means
 * the user has not touched the box. */
final class ShapeFontChoice {
    Boolean bold;
    Boolean italic;

    boolean boldOr(boolean fallback) {
        return bold != null ? bold : fallback;
    }

    boolean italicOr(boolean fallback) {
        return italic != null ? italic : fallback;
    }
}
