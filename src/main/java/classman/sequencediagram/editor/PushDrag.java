package classman.sequencediagram.editor;

import classman.sequencediagram.editor.push.SequenceModelEdits;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.rules.RuleViolation_V001;
import classman.sequencediagram.model.v001.rules.SequenceRuleChecker_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.util.HashSet;
import java.util.Set;

/** The dragging of something up or down which the push solver moves, with what has to move with it. Every mouse position
 * starts from the diagram as it was when the mouse went down, so the user can always get back. A position which can't
 * be laid out leaves the diagram as it was at the press. */
abstract class PushDrag implements DiagramGesture {
  private final SequenceDiagramModel_V001 model;
  private final double pressedY;
  private final SequenceRuleChecker_V001 ruleChecker = new SequenceRuleChecker_V001();
  private Set<String> violationsBefore;
  private double downwardLimit;
  private SequenceModelEdits edits;

  /** @param pressedY where the mouse went down, the distance moved is the distance of the mouse from there */
  PushDrag(SequenceDiagramModel_V001 model, double pressedY) {
    this.model = model;
    this.pressedY = pressedY;
  }

  /** @return what was written by moving the dragged thing down by the distance */
  protected abstract SequenceModelEdits pushDown(int distance);

  /** @return what was written by moving the dragged thing up by the distance */
  protected abstract SequenceModelEdits pushUp(int distance);

  /** @return how far the dragged thing may be moved down, asked on the diagram as it was at the press */
  protected double downwardLimit(SequenceDiagramModel_V001 diagram) {
    return Double.POSITIVE_INFINITY;
  }

  private Set<String> violationsOf(SequenceDiagramModel_V001 checked) {
    Set<String> described = new HashSet<>();
    for (RuleViolation_V001 violation : ruleChecker.check(checked)) {
      described.add(violation.toString());
    }
    return described;
  }

  /** Takes what is needed from the diagram as it was at the press, at the first move, so that a click costs nothing. */
  private void prepare() {
    if (violationsBefore == null) {
      downwardLimit = downwardLimit(model);
      violationsBefore = violationsOf(model);
    }
  }

  @Override
  public boolean hasMoved() {
    return edits != null && !edits.isEmpty();
  }

  /** Puts the dragged thing the distance below or above where it was which the mouse is away from where it went down, or
   * as far as it may go. */
  @Override
  public void to(Point2D at) {
    cancel();
    int distance = (int) Math.round(at.getY() - pressedY);
    try {
      prepare();
      edits = distance >= 0
        ? pushDown((int) Math.min(distance, Math.floor(downwardLimit)))
        : pushUp(-distance);
    }
    catch (IllegalArgumentException | IllegalStateException cannotBeLaidOut) {
      // The solver has taken back what it wrote, so the diagram stands as it did when the mouse went down.
      edits = null;
    }
  }

  @Override
  public boolean isAcceptable(SequenceDiagramLayout layout) {
    return violationsBefore.containsAll(violationsOf(model));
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
