package classman.diagram.common.editor;

import java.awt.geom.Point2D;

/** The end of a line which can be hung onto another target while it is dragged: it follows the target which the mouse
 * is on and stays on the one it caught last while the mouse is on none. A target without an ID is given one when the end
 * hangs onto it, and loses it again when the end moves on or the drag is put back. */
public class EndHanging {
  private final AttachCandidate own;
  private final AttachCandidatePicker picker;
  private AttachCandidate current;
  private AttachCandidate idGiven;

  /** @param own what the end hangs on when the drag starts
   * @param picker which target the mouse is on */
  public EndHanging(AttachCandidate own, AttachCandidatePicker picker) {
    this.own = own;
    this.picker = picker;
    this.current = own;
  }

  /** Hangs the end onto the target which the mouse is on, if it isn't hung onto it already.
   * @param tolerance how close the mouse has to come to a target to be on it
   * @return the target the end hangs on now */
  public AttachCandidate follow(Point2D mouse, double tolerance) {
    AttachCandidate picked = picker.at(mouse, tolerance);
    if (picked != null && !picked.isSameAs(current)) {
      takeGivenIdBack();
      if (!picked.hasId()) {
        picked.giveId();
        idGiven = picked;
      }
      current = picked;
    }
    return current;
  }

  /** @return the target the end hangs on now, which is the one it hung on at the start until it has moved to another */
  public AttachCandidate current() { return current; }

  /** Hangs the end onto what it hung on at the start again, and takes back the ID which was given. */
  public void putBack() {
    takeGivenIdBack();
    current = own;
  }

  private void takeGivenIdBack() {
    if (idGiven != null) {
      idGiven.takeIdBack();
      idGiven = null;
    }
  }
}
