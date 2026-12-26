package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.SelectionMarks;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.editor.push.PushSolver;
import classman.diagram.sequencediagram.editor.push.SequenceModelEdits;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** The dragging of a handle at the end of a message onto another lifeline (rule 12 of the editor specification), only
 * sideways: the message keeps its y. While dragging it shows the line as it would be, the head of the lifeline the end
 * would hang at, and the bar it would hang at, or a dashed ghost of the bar which would be made; the sides of a fragment
 * stop the line. When the user lets go over a lifeline, the end hangs there like the end of a new message
 * ({@link PushSolver#hangEnd}). Anywhere else nothing happens. */
class MessageEndDrag implements DiagramGesture {
  private final SequenceDiagramModel_V001 model;
  private final SequenceDiagramLayout layout;
  private final MessageArea area;
  private final boolean isSourceEnd;
  private final double tolerance;
  private final PushSolver solver;
  private final Supplier<NewBars> newBars;
  private final Consumer<AbstractElementModel_V001> ensureId;
  private final FragmentBarrier barrier;
  private final RuleViolations ruleViolations = new RuleViolations();
  private Set<String> violationsBefore;
  private boolean isIdGiven;
  private LifelineModel_V001 givenTo;
  private SequenceModelEdits edits;
  private double mouseX;
  private LifelineArea target;

  /** @param layout the layout of the diagram as it is when the handle is pressed
   * @param isSourceEnd true for the handle at the start of the arrow, false for the one at its end
   * @param tolerance how far from the line of a lifeline the mouse may be to be at it
   * @param newBars gives the helper which prepares the bars to add
   * @param ensureId gives an element an ID if it has none, for the lifeline the end is hung onto */
  MessageEndDrag(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, MessageArea area, boolean isSourceEnd,
                 double tolerance, PushSolver solver, Supplier<NewBars> newBars,
                 Consumer<AbstractElementModel_V001> ensureId) {
    this.model = model;
    this.layout = layout;
    this.area = area;
    this.isSourceEnd = isSourceEnd;
    this.tolerance = tolerance;
    this.solver = solver;
    this.newBars = newBars;
    this.ensureId = ensureId;
    this.barrier = new FragmentBarrier(layout, Math.round(area.arrowY), isSourceEnd ? area.toX : area.fromX);
    this.mouseX = isSourceEnd ? area.fromX : area.toX;
  }

  /** @return true if the end would hang at a lifeline now, so that letting go changes the diagram */
  @Override
  public boolean hasMoved() { return target != null; }

  @Override
  public void to(Point2D at) {
    mouseX = at.getX();
    LifelineArea hit = layout.areaAt(new Point2D.Double(mouseX, area.arrowY), tolerance);
    target = hit != null && canHangAt(hit) ? hit : null;
  }

  private boolean canHangAt(LifelineArea lifeline) {
    String id = lifeline.lifeline.id;
    String ownId = isSourceEnd ? area.message.fromId : area.message.toId;
    String otherId = isSourceEnd ? area.message.toId : area.message.fromId;
    boolean isOneOfTheEnds = id != null && (id.equals(ownId) || id.equals(otherId));
    boolean isThereYet = lifeline.head.getMaxY() <= area.arrowY;
    return !isOneOfTheEnds && isThereYet && !model.isEnded(id) && barrier.reaches(lifeline.centerX());
  }

  /** Hangs the end onto the lifeline: the bars it leaves and the ones it needs are written, see {@link PushSolver#hangEnd}.
   * A lifeline which had no ID gets one, which cancelling takes away again. */
  @Override
  public void finish() {
    violationsBefore = ruleViolations.of(model);
    isIdGiven = target.lifeline.id == null;
    givenTo = target.lifeline;
    ensureId.accept(target.lifeline);
    edits = solver.hangEnd(model, area.message, isSourceEnd, target.lifeline.id, this::activationsToAdd);
  }

  private List<ActivationModel_V001> activationsToAdd(SequenceDiagramLayout hung) {
    MessageModel_V001 message = area.message;
    Set<String> staying = Set.of(isSourceEnd ? message.toId : message.fromId);
    return ImplicitActivations.preparedForNewMessage(message, hung, staying, newBars.get());
  }

  @Override
  public boolean isAcceptable(SequenceDiagramLayout laidOut) {
    return violationsBefore.containsAll(ruleViolations.of(model));
  }

  /** The end is hung only when the mouse is let go, so the drop is tried and taken back to see whether it would work. */
  @Override
  public boolean isDropForbidden(SequenceDiagramLayout laidOut) {
    if (target == null) {
      return false;
    }
    try {
      finish();
      return !isAcceptable(laidOut);
    }
    catch (IllegalArgumentException | IllegalStateException cannotBeHung) {
      return true;
    }
    finally {
      cancel();
    }
  }

  @Override
  public void cancel() {
    if (edits != null) {
      edits.revert();
      edits = null;
    }
    if (isIdGiven) {
      givenTo.id = null;
      isIdGiven = false;
    }
  }

  @Override
  public SelectionMarks marks() {
    double fixedX = isSourceEnd ? area.toX : area.fromX;
    Line2D line = new Line2D.Double(fixedX, area.arrowY, barrier.clamp(mouseX), area.arrowY);
    List<Rectangle2D> frames = new ArrayList<>();
    List<Rectangle2D> dashedPlaces = new ArrayList<>();
    if (target != null) {
      frames.add(target.head);
      addBarMark(frames, dashedPlaces);
    }
    return SelectionMarks.hanging(line, frames, dashedPlaces);
  }

  /** The bar there is at the y is framed, but a call which ends at a running bar starts a nested one: that is a ghost.
   * Where there is no bar, a new one is a ghost. */
  private void addBarMark(List<Rectangle2D> frames, List<Rectangle2D> dashedPlaces) {
    String lifelineId = target.lifeline.id;
    boolean startsNested = !isSourceEnd && area.message.kind == MessageKind_V001.MESSAGE;
    Rectangle2D bar = BarMarks.framedBar(layout, lifelineId, area.arrowY, startsNested);
    Rectangle2D ghost = BarMarks.ghostBar(layout, lifelineId, target.centerX(), area.arrowY, startsNested);
    if (bar != null) {
      frames.add(bar);
    }
    if (ghost != null) {
      dashedPlaces.add(ghost);
    }
  }
}
