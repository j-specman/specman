package classman.sequencediagram.editor;

import classman.sequencediagram.editor.push.PushSolver;
import classman.sequencediagram.editor.push.SequenceModelEdits;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

/** The dragging of the arrow of a message up or down (rules 6 and 10 of the editor specification): the bar which the
 * message starts goes with it, and so does everything at that bar. Down it stops where the bars which it hangs at end
 * (the user lengthens a bar first, as in rule 6), so the bars stay as they are. */
class MessageDrag extends PushDrag {
  private final SequenceDiagramModel_V001 model;
  private final MessageModel_V001 message;
  private final PushSolver solver;

  MessageDrag(SequenceDiagramModel_V001 model, MessageModel_V001 message, PushSolver solver, double pressedY) {
    super(model, pressedY);
    this.model = model;
    this.message = message;
    this.solver = solver;
  }

  @Override
  protected SequenceModelEdits pushDown(int distance) {
    return solver.pushMessageDown(model, message, distance);
  }

  @Override
  protected SequenceModelEdits pushUp(int distance) {
    return solver.pushMessageUp(model, message, distance);
  }

  @Override
  protected double downwardLimit(SequenceDiagramModel_V001 diagram) {
    return solver.downwardLimitOfMessage(diagram, message);
  }
}
