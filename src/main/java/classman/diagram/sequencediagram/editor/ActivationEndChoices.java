package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.ArrayList;
import java.util.List;

/** The messages which an activation may end at when the user drags the bottom of its bar: from the lowest message which
 * touches its lifeline within the bar down (the bar can't be shorter than that), in the order of the time, and only those
 * which touch its lifeline: a bar which ended at a message of other lifelines would move whenever that message moves.
 * Where the bar already ends is always a choice. A message which a change set has added is no choice for a bar which no
 * change set has added: rejecting the change would delete the message and with it the bar. */
final class ActivationEndChoices {
  private ActivationEndChoices() {
  }

  static List<ActivationEnd> of(ActivationModel_V001 activation, SequenceDiagramLayout layout) {
    ActivationArea own = layout.areaOf(activation);
    List<MessageArea> rows = layout.messageAreas;
    int first = indexOf(activation.fromId, rows);
    int current = activation.toId != null ? indexOf(activation.toId, rows) : -1;
    int least = Math.max(first, lowestTouching(activation.lifelineId, rows, first, current >= 0 ? current : rows.size() - 1));
    List<ActivationEnd> choices = new ArrayList<>();
    for (int i = least; i < rows.size(); i++) {
      MessageModel_V001 message = rows.get(i).message;
      if (i == current || message.endsAt(activation.lifelineId) && mayEndAt(activation, message)) {
        choices.add(new ActivationEnd(message, ActivationArea.bottomEndingAt(own.bar.y, rows.get(i).arrowY)));
      }
    }
    return choices;
  }

  private static int indexOf(String messageId, List<MessageArea> rows) {
    for (int i = 0; i < rows.size(); i++) {
      if (messageId.equals(rows.get(i).message.id)) {
        return i;
      }
    }
    throw new IllegalArgumentException("The diagram has no message with the ID " + messageId);
  }

  /** @return the index of the last message between the two which touches the lifeline, the first index if there is none */
  private static int lowestTouching(String lifelineId, List<MessageArea> rows, int first, int last) {
    int lowest = first;
    for (int i = first; i <= last; i++) {
      if (rows.get(i).message.endsAt(lifelineId)) {
        lowest = i;
      }
    }
    return lowest;
  }

  private static boolean mayEndAt(ActivationModel_V001 activation, MessageModel_V001 message) {
    return activation.change != null || message.change == null;
  }
}
