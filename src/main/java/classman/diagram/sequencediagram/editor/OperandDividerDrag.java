package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.editor.push.MessageMover;
import classman.diagram.sequencediagram.editor.push.PushSolver;
import classman.diagram.sequencediagram.editor.push.SequenceModelEdits;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

/** The dragging of the line below an operand (rule 22 of the editor specification for the bottom of the box): the operand
 * gets higher or lower, what is below it moves with the line, and the line stops at what is inside of the operand. */
class OperandDividerDrag extends PushDrag {
  private final SequenceDiagramModel_V001 model;
  private final FragmentModel_V001 fragment;
  private final int operandIndex;
  private final MessageMover mover;
  private final double bottomBefore;

  /** @param bottomBefore the y of the line when the mouse went down */
  OperandDividerDrag(SequenceDiagramModel_V001 model, OperandDivider divider, PushSolver solver, double pressedY) {
    super(model, pressedY);
    this.model = model;
    this.fragment = divider.fragment.fragment;
    this.operandIndex = divider.operandIndex;
    this.mover = solver.messageMover();
    this.bottomBefore = divider.y();
  }

  @Override
  protected SequenceModelEdits pushDown(int distance) {
    return mover.operandBottom(model, fragment, operandIndex, (int) Math.round(bottomBefore + distance));
  }

  @Override
  protected SequenceModelEdits pushUp(int distance) {
    return mover.operandBottom(model, fragment, operandIndex, (int) Math.round(bottomBefore - distance));
  }
}
