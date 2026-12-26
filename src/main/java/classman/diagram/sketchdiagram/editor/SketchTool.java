package classman.diagram.sketchdiagram.editor;

import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;

/** The tools of the palette which are switched on and then used on the diagram: a press and a drag draw a line, with or
 * without an arrowhead at its end, or put a shape there, which a click gives its usual size and a drag the size which
 * is pulled open, or starts a text field with a click. */
public enum SketchTool {
    LINE(Arrowhead_V001.NONE, null),
    ARROW(Arrowhead_V001.OPEN, null),
    BOX(Arrowhead_V001.NONE, SketchShapeKind.BOX),
    ELLIPSE(Arrowhead_V001.NONE, SketchShapeKind.ELLIPSE),
    TRIANGLE(Arrowhead_V001.NONE, SketchShapeKind.TRIANGLE),
    TEXT_FIELD(Arrowhead_V001.NONE, null),
    ICON(Arrowhead_V001.NONE, null);

    final Arrowhead_V001 endArrowhead;
    /** The shape which the tool puts onto the diagram, null for a tool which draws a line. */
    final SketchShapeKind shape;

    SketchTool(Arrowhead_V001 endArrowhead, SketchShapeKind shape) {
        this.endArrowhead = endArrowhead;
        this.shape = shape;
    }

    /** @return true if the tool starts a new text field with a click, which is typed into at once */
    boolean isTextField() {
        return this == TEXT_FIELD;
    }

    /** @return true if the tool puts the icon of a configuration of the host onto the diagram, a click gives it its usual
     * size, a drag the size which is pulled open */
    boolean isIcon() {
        return this == ICON;
    }

    /** @return true if the tool puts a shape onto the diagram */
    boolean isPlacement() {
        return shape != null;
    }
}
