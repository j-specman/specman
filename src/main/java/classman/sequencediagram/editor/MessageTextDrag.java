package classman.sequencediagram.editor;

import classman.common.editor.TextMover;
import classman.common.model.v001.TextPlaceModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.render.MessageArea;

import java.awt.geom.Point2D;
import java.util.List;

/**
 * The dragging of the text of a message along its arrow, see {@link TextMover} for how the place is worked out. The
 * message keeps its row, only the text moves. Cancelling takes the place back.
 */
class MessageTextDrag implements DiagramGesture {
  private final MessageModel_V001 message;
  private final TextMover mover;
  private final TextPlaceModel_V001 placeBefore;
  private final double snapTolerance;
  private boolean moved;

  /** @param area the message as it is laid out before the drag
   * @param snapTolerance how close to the middle of the arrow the text has to come to snap to it */
  MessageTextDrag(MessageArea area, Point2D pressedAt, double snapTolerance) {
    this.message = area.message;
    this.mover = new TextMover(List.of(new Point2D.Double(area.fromX, area.arrowY),
      new Point2D.Double(area.toX, area.arrowY)), pressedAt, area.textArea);
    this.placeBefore = area.message.textPlace;
    this.snapTolerance = snapTolerance;
  }

  @Override
  public boolean hasMoved() { return moved; }

  @Override
  public void to(Point2D at) {
    moved = true;
    message.textPlace = mover.labelPlaceAt(at, snapTolerance);
  }

  @Override
  public void cancel() {
    if (moved) {
      message.textPlace = placeBefore;
      moved = false;
    }
  }
}
