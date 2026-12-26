package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.editor.push.SequenceModelEdits;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.util.Set;
import java.util.function.Supplier;

/** The dragging of something up or down which the push solver moves, with what has to move with it. Every mouse position
 * starts from the diagram as it was when the mouse went down, so the user can always get back. A position which can't
 * be laid out leaves the diagram as it was at the press. */
abstract class PushDrag implements DiagramGesture {
  private final SequenceDiagramModel_V001 model;
  private final double pressedY;
  private final RuleViolations ruleViolations = new RuleViolations();
  private Set<String> violationsBefore;
  private SequenceModelEdits edits;
  private Supplier<SequenceModelEdits> lastAllowedPush;
  private Supplier<SequenceModelEdits> lastJumpPush;

  /** @param pressedY where the mouse went down, the distance moved is the distance of the mouse from there */
  PushDrag(SequenceDiagramModel_V001 model, double pressedY) {
    this.model = model;
    this.pressedY = pressedY;
  }

  /** @return what was written by moving the dragged thing down by the distance */
  protected abstract SequenceModelEdits pushDown(int distance);

  /** @return what was written by moving the dragged thing up by the distance */
  protected abstract SequenceModelEdits pushUp(int distance);

  /** A drag which moves on the geometry and which the mouse takes to a place where it can't be dropped (the header row of
   * an operand, a fragment which doesn't cover a message, a border which splits the group) stays where it was last put
   * at a place where it can, and does not jump back to where the drag began and forth again while the mouse crosses the
   * place. The edits are marked as forbidden then, so the user is told.
   * @param edits what the push to the place has written
   * @param repeat pushes to the place again, to the same as what gave the edits
   * @return the edits which stand now */
  protected final SequenceModelEdits stayAtAllowedPlace(SequenceModelEdits edits,
                                                        Supplier<SequenceModelEdits> repeat) {
    if (!edits.isForbidden()) {
      lastAllowedPush = repeat;
      return stayAtLastJump(edits, repeat);
    }
    if (lastAllowedPush == null) {
      return edits;
    }
    edits.revert();
    SequenceModelEdits held = lastAllowedPush.get();
    held.markForbidden();
    return held;
  }

  /** A group which has jumped over an obstacle and which the mouse takes to a place where it has no room, further up or
   * on the way back down, stays at the place of its last jump, and does not fall back to the contact on the other side of
   * the obstacle. It follows the mouse again where it has room to jump, and where the mouse is no longer beyond the
   * obstacle. */
  private SequenceModelEdits stayAtLastJump(SequenceModelEdits edits, Supplier<SequenceModelEdits> repeat) {
    if (edits.isJumped()) {
      lastJumpPush = repeat;
      return edits;
    }
    if (edits.isHeldAtContact() && lastJumpPush != null) {
      edits.revert();
      return lastJumpPush.get();
    }
    lastJumpPush = null;
    return edits;
  }

  /** Takes what is needed from the diagram as it was at the press, at the first move, so that a click costs nothing. */
  private void prepare() {
    if (violationsBefore == null) {
      violationsBefore = ruleViolations.of(model);
    }
  }

  @Override
  public boolean hasMoved() {
    return edits != null && !edits.isEmpty();
  }

  /** Makes the writes of a step after the last move part of the drag, so that cancelling takes them back too. */
  protected final void adopt(SequenceModelEdits later) {
    edits.append(later);
  }

  /** Puts the dragged thing the distance below or above where it was which the mouse is away from where it went down, or
   * as far as it may go. */
  @Override
  public void to(Point2D at) {
    cancel();
    int distance = (int) Math.round(at.getY() - pressedY);
    try {
      prepare();
      edits = distance >= 0 ? pushDown(distance) : pushUp(-distance);
    }
    catch (IllegalArgumentException | IllegalStateException cannotBeLaidOut) {
      // The solver has taken back what it wrote, so the diagram stands as it did when the mouse went down.
      edits = null;
    }
  }

  @Override
  public boolean isAcceptable(SequenceDiagramLayout layout) {
    return !isPutInForbiddenPlace() && violationsBefore.containsAll(ruleViolations.of(model));
  }

  /** The place the drag has put something at takes no message (the header row of an operand): the user is told, even if
   * the push has stopped the message where it was. */
  @Override
  public boolean isDropForbidden(SequenceDiagramLayout layout) {
    return isPutInForbiddenPlace() || DiagramGesture.super.isDropForbidden(layout);
  }

  private boolean isPutInForbiddenPlace() {
    return edits != null && edits.isForbidden();
  }

  /** Puts everything back where it was when the mouse went down. */
  @Override
  public void cancel() {
    if (edits != null) {
      edits.revert();
      edits = null;
    }
  }
}
