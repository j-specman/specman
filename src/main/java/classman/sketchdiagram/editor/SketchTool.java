package classman.sketchdiagram.editor;

import classman.sketchdiagram.model.v001.Arrowhead_V001;

/** The tools of the palette which are switched on and then used on the diagram: a press and a drag draw a line, with or
 * without an arrowhead at its end. */
public enum SketchTool {
    LINE(Arrowhead_V001.NONE),
    ARROW(Arrowhead_V001.OPEN);

    final Arrowhead_V001 endArrowhead;

    SketchTool(Arrowhead_V001 endArrowhead) {
        this.endArrowhead = endArrowhead;
    }
}
