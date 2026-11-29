package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

/** A drag of one lifeline, which changes the model as the mouse moves and can put it back. */
abstract class LifelineGesture implements DiagramGesture {
  protected final LifelineModel_V001 lifeline;
  protected final LifelinePositionFreezer freezer;

  LifelineGesture(LifelineModel_V001 lifeline, LifelinePositionFreezer freezer) {
    this.lifeline = lifeline;
    this.freezer = freezer;
  }

  @Override
  public boolean hasMoved() { return freezer.isFrozen(); }

  /** A head which ends up closer to another one than allowed, or over it, is not fine. */
  @Override
  public boolean isAcceptable(SequenceDiagramLayout layout) {
    return !layout.isTooCloseToAnother(lifeline);
  }
}
