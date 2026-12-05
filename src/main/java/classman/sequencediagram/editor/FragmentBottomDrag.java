package classman.sequencediagram.editor;

import classman.sequencediagram.editor.push.MessageMover;
import classman.sequencediagram.editor.push.PushSolver;
import classman.sequencediagram.editor.push.SequenceModelEdits;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

/** The dragging of the bottom of a fragment box (rule 22 of the editor specification): the box gets higher or lower, the
 * last operand takes the difference, and the bottom stops at what is inside. Nothing can be dragged over the top, as with
 * the bars. */
class FragmentBottomDrag extends PushDrag {
  private final SequenceDiagramModel_V001 model;
  private final FragmentModel_V001 fragment;
  private final MessageMover mover;
  private final double bottomBefore;

  /** @param bottomBefore the y of the bottom of the box when the mouse went down */
  FragmentBottomDrag(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment, PushSolver solver, double bottomBefore,
                     double pressedY) {
    super(model, pressedY);
    this.model = model;
    this.fragment = fragment;
    this.mover = solver.messageMover();
    this.bottomBefore = bottomBefore;
  }

  @Override
  protected SequenceModelEdits pushDown(int distance) {
    return mover.fragmentBottom(model, fragment, (int) Math.round(bottomBefore + distance));
  }

  @Override
  protected SequenceModelEdits pushUp(int distance) {
    return mover.fragmentBottom(model, fragment, (int) Math.round(bottomBefore - distance));
  }
}
