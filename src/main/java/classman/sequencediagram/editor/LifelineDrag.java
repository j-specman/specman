package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.render.LifelineArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;

/** The dragging of one lifeline sideways. It changes the position in the model as the mouse moves and can put it back.
 * The other lifelines keep their places, see {@link LifelinePositionFreezer}. */
class LifelineDrag {
  private final LifelineModel_V001 lifeline;
  private final double pressedX;
  private final double startCenterX;
  private final int smallestCenterX;
  private final LifelinePositionFreezer freezer;

  /** @param startLayout the diagram before the drag */
  LifelineDrag(LifelineModel_V001 lifeline, double pressedX, SequenceDiagramLayout startLayout,
               LifelinePositionFreezer freezer) {
    LifelineArea area = startLayout.areaOf(lifeline);
    this.lifeline = lifeline;
    this.pressedX = pressedX;
    this.startCenterX = area.centerX();
    this.smallestCenterX = (int) Math.ceil(area.head.getWidth() / 2);
    this.freezer = freezer;
  }

  boolean hasMoved() { return freezer.isFrozen(); }

  LifelineModel_V001 lifeline() { return lifeline; }

  /** Puts the lifeline where it is when the mouse is at the given point, but not so far left that its head crosses the
   * left edge of the diagram, which is at x = 0. The y of the mouse doesn't matter: a lifeline only moves sideways. */
  void to(Point2D at) {
    freezer.freeze();
    lifeline.x = Math.max(smallestCenterX, (int) Math.round(startCenterX + at.getX() - pressedX));
  }

  /** Puts everything back where it was before the first move. */
  void cancel() {
    freezer.restore();
  }
}
