package classman.sketchdiagram.editor;

import classman.sketchdiagram.model.v001.Arrowhead_V001;

/** The state of the controls for the look of a line in its style dialog, which the preview reads: the arrowheads and the
 * outline. null means the user has not touched the arrowhead, so lines which differ keep what they have. */
final class LineLookChoice {
    Arrowhead_V001 startArrowhead;
    Arrowhead_V001 endArrowhead;
    final OutlineChoice outline = new OutlineChoice();
}
