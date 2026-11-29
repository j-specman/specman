package classman.sequencediagram.model.v001;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.common.model.v001.TextChangeModel_V001;

/** Model of a message or a return: an arrow from one lifeline to another. The order of the messages is the time. */
public class MessageModel_V001 extends AbstractElementModel_V001 {
    public MessageKind_V001 kind;
    /** The ID of the lifeline the arrow starts at. */
    public String fromId;
    /** The ID of the lifeline the arrow ends at. */
    public String toId;
    /** Null if there is no text. Line breaks are real newline characters, not the two characters \n. */
    public String text;
    /** Null if no change set changed the text. A removed text is the empty string with the mark. */
    public TextChangeModel_V001 textChange;

    public MessageModel_V001(MessageKind_V001 kind, String fromId, String toId) {
        this.kind = kind;
        this.fromId = fromId;
        this.toId = toId;
    }

    /** @return true if the arrow starts or ends at the lifeline with the ID */
    public boolean endsAt(String lifelineId) {
        return lifelineId.equals(fromId) || lifelineId.equals(toId);
    }
}
