package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.List;

/** A drag of one or several lifelines, which changes the model as the mouse moves and can put it back. */
abstract class LifelineGesture implements DiagramGesture {
  protected final List<LifelineModel_V001> lifelines;
  protected final LifelinePositionFreezer freezer;

  LifelineGesture(List<LifelineModel_V001> lifelines, LifelinePositionFreezer freezer) {
    this.lifelines = lifelines;
    this.freezer = freezer;
  }

  @Override
  public boolean hasMoved() { return freezer.isFrozen(); }

  /** A head which ends up closer to a head which stays than allowed, or over it, is not fine. Heads which move together
   * keep their distances. */
  @Override
  public boolean isAcceptable(SequenceDiagramLayout layout) {
    return lifelines.stream().noneMatch(lifeline -> layout.isTooCloseToAnother(lifeline, lifelines));
  }
}
