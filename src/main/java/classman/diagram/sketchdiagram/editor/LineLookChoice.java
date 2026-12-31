package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.OutlineChoice;
import classman.diagram.sketchdiagram.model.v001.ArrowSize_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;

/** The state of the controls for the look of a line in its style dialog, which the preview reads: the arrowheads and the
 * outline. null means the user has not touched the kind or the size of an arrowhead, so lines which differ keep what
 * they have. */
final class LineLookChoice {
    Arrowhead_V001 startArrowhead;
    Arrowhead_V001 endArrowhead;
    ArrowSize_V001 startArrowSize;
    ArrowSize_V001 endArrowSize;
    final OutlineChoice outline = new OutlineChoice();
}
