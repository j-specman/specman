package classman.diagram.common.editor;

import java.awt.geom.Point2D;

/** Tells what the mouse is on while the end of an anchor line is dragged: the rule of a kind of diagram. */
@FunctionalInterface
public interface AttachCandidatePicker {
  /** @param tolerance how close the mouse has to come to a candidate to be on it
   * @return the candidate the end would be hung onto, null if the mouse is on none */
  AttachCandidate at(Point2D mouse, double tolerance);
}
