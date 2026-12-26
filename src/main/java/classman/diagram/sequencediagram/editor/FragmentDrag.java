package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.editor.push.MessageMover;
import classman.diagram.sequencediagram.editor.push.PushSolver;
import classman.diagram.sequencediagram.editor.push.SequenceModelEdits;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

/** The dragging of a fragment up or down by its pentagon (rule 21 of the editor specification): the box moves with
 * everything inside of it and only vertically, what follows moves on when the fragment goes down, and the fragment stops
 * at what is above it when it goes up. */
class FragmentDrag extends PushDrag {
  private final SequenceDiagramModel_V001 model;
  private final FragmentModel_V001 fragment;
  private final MessageMover mover;

  FragmentDrag(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment, PushSolver solver, double pressedY) {
    super(model, pressedY);
    this.model = model;
    this.fragment = fragment;
    this.mover = solver.messageMover();
  }

  @Override
  protected SequenceModelEdits pushDown(int distance) {
    return stayAtAllowedPlace(mover.fragmentDown(model, fragment, distance),
      () -> mover.fragmentDown(model, fragment, distance));
  }

  @Override
  protected SequenceModelEdits pushUp(int distance) {
    return stayAtAllowedPlace(mover.fragmentUp(model, fragment, distance),
      () -> mover.fragmentUp(model, fragment, distance));
  }
}
