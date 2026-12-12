package classman.sketchdiagram.editor;

/** The tools of the palette which are switched on and then used on the diagram: a press and a drag draw a line, with or
 * without an arrowhead at its end. */
public enum SketchTool {
    LINE(false),
    ARROW(true);

    final boolean endArrow;

    SketchTool(boolean endArrow) {
        this.endArrow = endArrow;
    }
}
