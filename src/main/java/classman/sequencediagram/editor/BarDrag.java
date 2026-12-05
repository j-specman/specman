package classman.sequencediagram.editor;

import classman.sequencediagram.editor.push.MessageMover;
import classman.sequencediagram.editor.push.PushSolver;
import classman.sequencediagram.editor.push.SequenceModelEdits;
import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

/** The dragging of the body of a bar up or down (rules 5 to 9 of the editor specification): the bar takes all the messages
 * at it along, the bars which they reach get longer, and what follows moves on. */
class BarDrag extends PushDrag {
  private final SequenceDiagramModel_V001 model;
  private final ActivationModel_V001 bar;
  private final PushSolver solver;
  private final MessageMover mover;
  private Boolean movesOnGeometry;

  BarDrag(SequenceDiagramModel_V001 model, ActivationModel_V001 bar, PushSolver solver, double pressedY) {
    super(model, pressedY);
    this.model = model;
    this.bar = bar;
    this.solver = solver;
    this.mover = solver.messageMover();
  }

  @Override
  protected SequenceModelEdits pushDown(int distance) {
    return stayAtAllowedPlace(push(true, distance), movesOnGeometry(), () -> push(true, distance));
  }

  @Override
  protected SequenceModelEdits pushUp(int distance) {
    return stayAtAllowedPlace(push(false, distance), movesOnGeometry(), () -> push(false, distance));
  }

  private SequenceModelEdits push(boolean isDown, int distance) {
    if (movesOnGeometry()) {
      return isDown ? mover.barDown(model, bar, distance) : mover.barUp(model, bar, distance);
    }
    return isDown ? solver.pushBarDown(model, bar, distance) : solver.pushBarUp(model, bar, distance);
  }

  /** @return true if the bar is moved on the geometry, see {@link MessageMover}; asked before the first move, while the
   * model is as it was at the press */
  private boolean movesOnGeometry() {
    if (movesOnGeometry == null) {
      movesOnGeometry = mover.movesOnGeometry(model, bar);
    }
    return movesOnGeometry;
  }
}
