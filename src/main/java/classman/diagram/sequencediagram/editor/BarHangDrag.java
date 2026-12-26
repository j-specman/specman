package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.editor.push.PushSolver;
import classman.diagram.sequencediagram.editor.push.SequenceModelEdits;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.util.Set;
import java.util.function.Consumer;

/** The dragging of a bar sideways onto another lifeline: as soon as the mouse is over the head column of a lifeline which
 * the bar fits onto, the bar, the bars inside of it and the arrows at them really stand there, see
 * {@link PushSolver#hangBar}. Over the column of the lifeline it came from, or beside all of them, the diagram is as it
 * was. Over a lifeline where it doesn't fit, or where a fragment doesn't cover what would hang there, nothing moves and
 * the user is told that letting go would do nothing. */
class BarHangDrag implements DiagramGesture {
  private final SequenceDiagramModel_V001 model;
  private final SequenceDiagramLayout layout;
  private final ActivationModel_V001 bar;
  private final PushSolver solver;
  private final Consumer<AbstractElementModel_V001> ensureId;
  private final RuleViolations ruleViolations = new RuleViolations();
  private Set<String> violationsBefore;
  private SequenceModelEdits edits;
  private LifelineModel_V001 givenTo;
  private LifelineModel_V001 placedAt;
  private boolean isRefused;

  /** @param layout the layout of the diagram as it is when the mouse goes down: where the lifeline columns are
   * @param ensureId gives a lifeline without an ID one, which cancelling takes away again */
  BarHangDrag(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, ActivationModel_V001 bar, PushSolver solver,
              Consumer<AbstractElementModel_V001> ensureId) {
    this.model = model;
    this.layout = layout;
    this.bar = bar;
    this.solver = solver;
    this.ensureId = ensureId;
  }

  @Override
  public boolean hasMoved() {
    return edits != null;
  }

  @Override
  public void to(Point2D at) {
    LifelineArea column = columnAt(at.getX());
    if (column == null) {
      isRefused = false;
      return;
    }
    revert();
    isRefused = false;
    if (column.lifeline.id != null && column.lifeline.id.equals(bar.lifelineId)) {
      placedAt = null;
      return;
    }
    if (violationsBefore == null) {
      violationsBefore = ruleViolations.of(model);
    }
    if (!hangOnto(column.lifeline)) {
      isRefused = true;
      if (placedAt != null && !hangOnto(placedAt)) {
        placedAt = null;
      }
    }
  }

  /** @return the lifeline whose head the x is over, null if it is over none */
  private LifelineArea columnAt(double x) {
    for (LifelineArea area : layout.lifelineAreas) {
      if (x >= area.head.getX() && x <= area.head.getMaxX()) {
        return area;
      }
    }
    return null;
  }

  /** @return true if the bar hangs at the lifeline now; if not, nothing stays written */
  private boolean hangOnto(LifelineModel_V001 lifeline) {
    boolean isIdGiven = lifeline.id == null;
    ensureId.accept(lifeline);
    edits = tryToHangOnto(lifeline.id);
    if (edits == null) {
      if (isIdGiven) {
        lifeline.id = null;
      }
      return false;
    }
    placedAt = lifeline;
    givenTo = isIdGiven ? lifeline : null;
    return true;
  }

  /** @return what hanging the bar onto the lifeline has written, null if it doesn't fit or breaks a rule, in which case
   * nothing stays written */
  private SequenceModelEdits tryToHangOnto(String lifelineId) {
    try {
      if (!solver.canHangBar(model, bar, lifelineId)) {
        return null;
      }
      SequenceModelEdits written = solver.hangBar(model, bar, lifelineId);
      if (violationsBefore.containsAll(ruleViolations.of(model))) {
        return written;
      }
      written.revert();
      return null;
    }
    catch (IllegalArgumentException | IllegalStateException cannotBeLaidOut) {
      return null;
    }
  }

  /** @return true while the mouse is over a lifeline which the bar can't be hung onto */
  @Override
  public boolean isDropForbidden(SequenceDiagramLayout laidOut) {
    return isRefused;
  }

  @Override
  public void cancel() {
    revert();
    placedAt = null;
  }

  private void revert() {
    if (edits != null) {
      edits.revert();
      edits = null;
    }
    if (givenTo != null) {
      givenTo.id = null;
      givenTo = null;
    }
  }
}
