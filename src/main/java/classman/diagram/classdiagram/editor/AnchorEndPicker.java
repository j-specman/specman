package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.AttachCandidate;
import classman.diagram.common.editor.AttachCandidatePicker;

import java.awt.geom.Point2D;
import java.util.Set;
import java.util.function.Supplier;

/** Tells which class, attribute, method or relation the end of an anchor line is hung onto while its handle is dragged:
 * the one a new anchor would end at, see {@link ConnectionTargets#closestForAnchor}, but not one the note is attached
 * to by another line already. A target without an ID is given one when the end hangs onto it. */
class AnchorEndPicker implements AttachCandidatePicker {
  private final ConnectionTargets targets;
  private final Set<String> takenIds;
  private final Supplier<String> newId;

  /** @param takenIds the IDs of what the note is attached to by its other lines
   * @param newId gives an ID which no element has */
  AnchorEndPicker(ConnectionTargets targets, Set<String> takenIds, Supplier<String> newId) {
    this.targets = targets;
    this.takenIds = takenIds;
    this.newId = newId;
  }

  @Override
  public AttachCandidate at(Point2D mouse, double tolerance) {
    ConnectionTarget target = targets.closestForAnchor(mouse, tolerance);
    if (target == null || target.id() != null && takenIds.contains(target.id())) {
      return null;
    }
    return target.asCandidate(newId);
  }
}
