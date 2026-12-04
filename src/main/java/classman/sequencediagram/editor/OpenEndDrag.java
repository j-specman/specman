package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.render.MessageArea;

import java.awt.geom.Point2D;

/**
 * The dragging of the dot of a lost or found message sideways. The dot may go to either side of the lifeline at the other
 * end of the arrow, but never closer to it than {@link MessageArea#MIN_OPEN_END_DISTANCE}. The message keeps its row.
 * Cancelling takes the place back.
 */
class OpenEndDrag implements DiagramGesture {
  private final MessageModel_V001 message;
  private final Integer xBefore;
  private final double lifelineX;
  private final double grabOffset;
  private final double sideBefore;
  private boolean moved;

  /** @param area the message as it is laid out before the drag
   * @param lifelineX the x of the middle of the lifeline at the other end of the arrow
   * @param pressedX the x where the dot was grabbed */
  OpenEndDrag(MessageArea area, double lifelineX, double pressedX) {
    this.message = area.message;
    this.xBefore = area.message.openEndX;
    this.lifelineX = lifelineX;
    this.grabOffset = area.openEndX() - pressedX;
    this.sideBefore = Math.signum(area.openEndX() - lifelineX);
  }

  @Override
  public boolean hasMoved() { return moved; }

  @Override
  public void to(Point2D at) {
    moved = true;
    double fromLifeline = at.getX() + grabOffset - lifelineX;
    double side = fromLifeline == 0 ? sideBefore : Math.signum(fromLifeline);
    double distance = Math.max(MessageArea.MIN_OPEN_END_DISTANCE, Math.abs(fromLifeline));
    double x = Math.max(MessageArea.OPEN_END_RADIUS, lifelineX + side * distance);
    message.openEndX = (int) Math.round(x);
  }

  @Override
  public void cancel() {
    if (moved) {
      message.openEndX = xBefore;
      moved = false;
    }
  }
}
