package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.LifelineModel_V001;

import java.awt.geom.Point2D;

/** A drag of one lifeline, which changes the model as the mouse moves and can put it back. */
abstract class LifelineGesture {
  protected final LifelineModel_V001 lifeline;
  protected final LifelinePositionFreezer freezer;

  LifelineGesture(LifelineModel_V001 lifeline, LifelinePositionFreezer freezer) {
    this.lifeline = lifeline;
    this.freezer = freezer;
  }

  /** @return true once the first move has changed the model */
  boolean hasMoved() { return freezer.isFrozen(); }

  LifelineModel_V001 lifeline() { return lifeline; }

  /** Shows the dragged lifeline where it is when the mouse is at the given point. */
  abstract void to(Point2D at);

  /** Puts everything back where it was before the first move. */
  abstract void cancel();
}
