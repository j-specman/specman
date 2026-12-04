package classman.sequencediagram.editor;

import classman.sequencediagram.editor.push.PushSolver;
import classman.sequencediagram.editor.push.SequenceModelEdits;
import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.rules.RuleViolation_V001;
import classman.sequencediagram.model.v001.rules.SequenceRuleChecker_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The dragging of the body of a bar up or down (rules 5 to 9 of the editor specification): the bar takes all the messages
 * at it along, and the {@link PushSolver} works out what that does to the rest. Every mouse position starts from the
 * diagram as it was when the mouse went down, so the user can always get back. A position which can't be laid out
 * leaves the bar where it was. */
class BarDrag implements DiagramGesture {
  private final SequenceDiagramModel_V001 model;
  private final ActivationModel_V001 bar;
  private final PushSolver solver;
  private final double pressedY;
  private final SequenceRuleChecker_V001 ruleChecker = new SequenceRuleChecker_V001();
  private Set<String> violationsBefore;
  private SequenceModelEdits edits;

  /** @param pressedY where the mouse went down, the distance of the bar is the distance of the mouse from there */
  BarDrag(SequenceDiagramModel_V001 model, ActivationModel_V001 bar, PushSolver solver, double pressedY) {
    this.model = model;
    this.bar = bar;
    this.solver = solver;
    this.pressedY = pressedY;
  }

  /** Takes the rules which the diagram breaks at the press, at the first move, so that a click costs nothing. */
  private void prepare() {
    if (violationsBefore == null) {
      violationsBefore = violationsOf(model);
    }
  }

  private Set<String> violationsOf(SequenceDiagramModel_V001 checked) {
    List<RuleViolation_V001> violations = ruleChecker.check(checked);
    Set<String> described = new HashSet<>();
    for (RuleViolation_V001 violation : violations) {
      described.add(violation.toString());
    }
    return described;
  }

  @Override
  public boolean hasMoved() {
    return edits != null && !edits.isEmpty();
  }

  /** Puts the bar the distance below or above where it was which the mouse is away from where it went down, or as far
   * as it may go. */
  @Override
  public void to(Point2D at) {
    cancel();
    int distance = (int) Math.round(at.getY() - pressedY);
    try {
      prepare();
      edits = distance >= 0
        ? solver.pushBarDown(model, bar, distance)
        : solver.pushBarUp(model, bar, -distance);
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
