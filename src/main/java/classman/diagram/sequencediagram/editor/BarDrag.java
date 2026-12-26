package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.editor.push.MessageMover;
import classman.diagram.sequencediagram.editor.push.PushSolver;
import classman.diagram.sequencediagram.editor.push.SequenceModelEdits;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

/** The dragging of the body of a bar up or down (rules 5 to 9 of the editor specification): the bar takes all the messages
 * at it along, the bars which they reach get longer, and what follows moves on. */
class BarDrag extends PushDrag {
  private final SequenceDiagramModel_V001 model;
  private final ActivationModel_V001 bar;
  private final MessageMover mover;

  BarDrag(SequenceDiagramModel_V001 model, ActivationModel_V001 bar, PushSolver solver, double pressedY) {
    super(model, pressedY);
    this.model = model;
    this.bar = bar;
    this.mover = solver.messageMover();
  }

  @Override
  protected SequenceModelEdits pushDown(int distance) {
    return stayAtAllowedPlace(mover.barDown(model, bar, distance), () -> mover.barDown(model, bar, distance));
  }

  @Override
  protected SequenceModelEdits pushUp(int distance) {
    return stayAtAllowedPlace(mover.barUp(model, bar, distance), () -> mover.barUp(model, bar, distance));
  }
}
