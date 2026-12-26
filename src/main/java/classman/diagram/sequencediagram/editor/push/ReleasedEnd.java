package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.MessageModel_V001;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The end of a message which a drag has taken out of the bar it hung at: it hangs where the drop puts it. */
public final class ReleasedEnd {
  public final MessageModel_V001 message;
  /** True for the start of the arrow, false for its end. */
  public final boolean atStart;

  ReleasedEnd(MessageModel_V001 message, boolean atStart) {
    this.message = message;
    this.atStart = atStart;
  }

  /** @return the ID of the lifeline the released end stands on */
  public String lifelineId() {
    return atStart ? message.fromId : message.toId;
  }

  /** @return the messages which have a released end, each once, in the order of the list */
  public static Set<MessageModel_V001> messagesOf(List<ReleasedEnd> ends) {
    Set<MessageModel_V001> messages = new LinkedHashSet<>();
    for (ReleasedEnd end : ends) {
      messages.add(end.message);
    }
    return messages;
  }
}
