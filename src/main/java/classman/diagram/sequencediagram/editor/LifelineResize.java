package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.ResizeSide;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** The dragging of the left or right side of a head, which gives it a width of its own. The opposite side stays where
 * it is, so the middle of the lifeline moves by half of the change of the width. The head doesn't get narrower than its
 * layout allows, which is the widest word of its name. A lifeline which is resized has a position afterwards, like all
 * the others, see {@link LifelinePositionFreezer}. */
class LifelineResize extends LifelineGesture {
  private final LifelineModel_V001 lifeline;
  private final ResizeSide side;
  private final Rectangle2D startHead;
  private final double minimumWidth;
  private final Integer widthBefore;

  /** @param startLayout the diagram before the drag
   * @param minimumWidth the width below which the head can't be made, in units of the diagram */
  LifelineResize(LifelineModel_V001 lifeline, ResizeSide side, SequenceDiagramLayout startLayout, double minimumWidth,
                 LifelinePositionFreezer freezer) {
    super(List.of(lifeline), freezer);
    this.lifeline = lifeline;
    this.side = side;
    this.startHead = startLayout.areaOf(lifeline).head;
    this.minimumWidth = minimumWidth;
    this.widthBefore = lifeline.width;
  }

  /** Gives the head the width which puts the dragged side where the mouse is, but not so far left that the head crosses
   * the left edge of the diagram, which is at x = 0. */
  @Override
  public void to(Point2D at) {
    freezer.freeze();
    double left = startHead.getMinX();
    double right = startHead.getMaxX();
    long width = side == ResizeSide.RIGHT
      ? Math.round(at.getX() - left)
      : Math.min(Math.round(right), Math.round(right - at.getX()));
    int newWidth = (int) Math.max(width, Math.ceil(minimumWidth));
    double newLeft = side == ResizeSide.RIGHT ? left : right - newWidth;
    lifeline.width = newWidth;
    lifeline.x = (int) Math.round(newLeft + newWidth / 2.0);
  }

  /** Puts the width and all positions back as they were before the first move. */
  @Override
  public void cancel() {
    freezer.restore();
    lifeline.width = widthBefore;
  }
}
