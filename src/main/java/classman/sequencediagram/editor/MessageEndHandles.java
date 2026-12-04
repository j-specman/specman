package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.render.MessageArea;

import java.awt.geom.Point2D;
import java.util.List;

/** The handles at the ends of a selected message, where the user hangs the end onto another lifeline (rule 12 of the
 * editor specification). A handle stands where the arrow meets its bar, so a hidden meeting point is shown by where it
 * is. Only a plain call or asynchronous message has them: a self message can't leave its bar, a create, delete and
 * return are fixed, a lost or found message has a dot instead of an end, and what a change set has removed is no
 * message to change. */
final class MessageEndHandles {
  static final int SOURCE = 0;
  static final int TARGET = 1;

  private MessageEndHandles() {
  }

  /** @return true if the ends of the message can be hung onto other lifelines */
  static boolean canBeHung(MessageModel_V001 message) {
    boolean isPlain = message.kind == MessageKind_V001.MESSAGE || message.kind == MessageKind_V001.ASYNC;
    return isPlain && !message.isLost() && !message.isFound() && !message.isSelf() && !message.isRemoved()
      && !message.isDraft;
  }

  /** @return the point of the start of the arrow, then the point of its end; none if the message has no handles */
  static List<Point2D> of(MessageArea area) {
    if (!canBeHung(area.message)) {
      return List.of();
    }
    return List.of(new Point2D.Double(area.fromX, area.arrowY), new Point2D.Double(area.toX, area.arrivalY));
  }
}
