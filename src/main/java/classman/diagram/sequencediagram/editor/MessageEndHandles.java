package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceBarLinks_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/** The handles at the ends of a selected message, where the user hangs the end onto another lifeline (rule 12 of the
 * editor specification). A handle stands where the arrow meets its bar, so a hidden meeting point is shown by where it
 * is. Only a plain call or asynchronous message has them: a self message can't leave its bar, a create, delete and
 * return are fixed, a lost or found message has a dot instead of an end, and what a change set has removed is no
 * message to change. An end at a bar which the message starts has a handle only if no other message is at that bar: the
 * bar goes with the move, and while changes are tracked only a bar which a change set has added may go. */
final class MessageEndHandles {
  private MessageEndHandles() {
  }

  /** @return true if the ends of the message can be hung onto other lifelines at all */
  static boolean canBeHung(MessageModel_V001 message) {
    boolean isPlain = message.kind == MessageKind_V001.MESSAGE || message.kind == MessageKind_V001.ASYNC;
    return isPlain && !message.isLost() && !message.isFound() && !message.isSelf() && !message.isRemoved()
      && !message.isDraft;
  }

  /** @param isTracking true while changes are tracked
   * @return for each handle, in the order of {@link #pointsOf}, true if it is the one at the start of the arrow, false
   * if it is the one at its end; none if the message has no handles */
  static List<Boolean> sidesOf(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, MessageArea area,
                               boolean isTracking) {
    List<Boolean> sides = new ArrayList<>();
    if (canBeHung(area.message)) {
      for (boolean atStart : new boolean[] {true, false}) {
        if (canLeave(model, layout, area.message, atStart, isTracking)) {
          sides.add(atStart);
        }
      }
    }
    return sides;
  }

  /** @return the points of the handles of the message: where the arrow starts and ends, for the ends which have one */
  static List<Point2D> pointsOf(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, MessageArea area,
                                boolean isTracking) {
    List<Point2D> points = new ArrayList<>();
    for (boolean isStart : sidesOf(model, layout, area, isTracking)) {
      points.add(isStart ? new Point2D.Double(area.fromX, area.arrowY) : new Point2D.Double(area.toX, area.arrivalY));
    }
    return points;
  }

  private static boolean canLeave(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout,
                                  MessageModel_V001 message, boolean atStart, boolean isTracking) {
    ActivationArea bar = layout.activationOf(message, atStart);
    ActivationModel_V001 activation = bar != null ? bar.activation : null;
    boolean isStarting = activation != null && message.id != null && message.id.equals(activation.fromId);
    if (!isStarting) {
      return true;
    }
    boolean isAlone = SequenceBarLinks_V001.linkedMessages(model, activation).size() == 1;
    boolean isAdded = activation.change != null && activation.change.type == ChangeType_V001.ADDED;
    return isAlone && (!isTracking || isAdded);
  }
}
