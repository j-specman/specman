package classman.sketchdiagram.editor;

import classman.sketchdiagram.model.v001.Arrowhead_V001;

/** The tools of the palette which are switched on and then used on the diagram: a press and a drag draw a line, with or
 * without an arrowhead at its end, or put a shape there, which a click gives its usual size and a drag the size which
 * is pulled open. */
public enum SketchTool {
    LINE(Arrowhead_V001.NONE, null),
    ARROW(Arrowhead_V001.OPEN, null),
    BOX(Arrowhead_V001.NONE, SketchShapeKind.BOX),
    ELLIPSE(Arrowhead_V001.NONE, SketchShapeKind.ELLIPSE),
    TRIANGLE(Arrowhead_V001.NONE, SketchShapeKind.TRIANGLE);

    final Arrowhead_V001 endArrowhead;
    /** The shape which the tool puts onto the diagram, null for a tool which draws a line. */
    final SketchShapeKind shape;

    SketchTool(Arrowhead_V001 endArrowhead, SketchShapeKind shape) {
        this.endArrowhead = endArrowhead;
        this.shape = shape;
    }

    /** @return true if the tool puts a shape onto the diagram */
    boolean isPlacement() {
        return shape != null;
    }
}
