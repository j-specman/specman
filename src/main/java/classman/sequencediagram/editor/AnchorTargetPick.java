package classman.sequencediagram.editor;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.common.render.AttachTarget;
import classman.common.render.BoxAttachTarget;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.LifelineArea;
import classman.sequencediagram.render.LifelineAttachTarget;
import classman.sequencediagram.render.MessageArea;
import classman.sequencediagram.render.MessageAttachTarget;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Set;

/** What an anchor line would end at where the mouse is: a lifeline (the head or its line), a message (text or
 * arrow) or a fragment (its pentagon, border, lines between operands or guards, not the room inside), with its frame
 * and the target the line ends at. The lifeline is looked at first where an arrow meets it, the fragment last.
 * What a change set has removed is no target, nor is a message which hangs on a removed lifeline. */
class AnchorTargetPick {
  final AbstractElementModel_V001 element;
  final Rectangle2D frame;
  final AttachTarget target;

  private AnchorTargetPick(AbstractElementModel_V001 element, Rectangle2D frame, AttachTarget target) {
    this.element = element;
    this.frame = frame;
    this.target = target;
  }

  /** @param tolerance how far from a line or arrow the mouse may be to be at it
   * @param takenIds the IDs of what is no target: what the note is attached to by another line already
   * @return the pick, null if the mouse is on a note, on nothing, or on something which is no target */
  static AnchorTargetPick at(SequenceDiagramLayout layout, Point2D point, double tolerance, Set<String> takenIds) {
    if (layout.noteAreaAt(point, tolerance) != null) {
      return null;
    }
    LifelineArea lifeline = layout.areaAt(point, tolerance);
    if (lifeline != null) {
      return isFree(lifeline.lifeline, takenIds) && !lifeline.lifeline.isRemoved()
        ? new AnchorTargetPick(lifeline.lifeline, lifeline.head, new LifelineAttachTarget(lifeline)) : null;
    }
    MessageArea message = layout.messageAreaAt(point, tolerance);
    if (message != null) {
      return isFree(message.message, takenIds) && !isGone(layout, message.message)
        ? new AnchorTargetPick(message.message, message.frame(), new MessageAttachTarget(message)) : null;
    }
    FragmentArea fragment = FragmentHits.selectableAt(layout, point, tolerance);
    return fragment != null && isFree(fragment.fragment, takenIds) && !fragment.fragment.isRemoved()
      ? new AnchorTargetPick(fragment.fragment, fragment.box, new BoxAttachTarget(fragment.box)) : null;
  }

  /** @return true if a change set has removed the message or a lifeline it hangs on */
  private static boolean isGone(SequenceDiagramLayout layout, MessageModel_V001 message) {
    return message.isRemoved() || isOnRemovedLifeline(layout, message.fromId)
      || isOnRemovedLifeline(layout, message.toId);
  }

  /** @param lifelineId null for the open end of a lost or found message, which hangs on nothing */
  private static boolean isOnRemovedLifeline(SequenceDiagramLayout layout, String lifelineId) {
    return lifelineId != null && layout.lifelineAreaWithId(lifelineId).lifeline.isRemoved();
  }

  private static boolean isFree(AbstractElementModel_V001 candidate, Set<String> takenIds) {
    return candidate.id == null || !takenIds.contains(candidate.id);
  }
}
