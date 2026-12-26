package classman.diagram.sequencediagram.model.v001;

import classman.model.v001.shared.TextChangeModel_V001;
import classman.diagram.common.model.v001.TextPlaceModel_V001;

/** Model of a message or a return: an arrow from one lifeline to another. The order of the messages is the time. */
public class MessageModel_V001 extends EventModel_V001 {
    public MessageKind_V001 kind;
    /** The ID of the lifeline the arrow starts at, null for a found message, whose arrow starts in a dot. */
    public String fromId;
    /** The ID of the lifeline the arrow ends at, null for a lost message, whose arrow ends in a dot. */
    public String toId;
    /** The x of the middle of the dot of a lost or found message, null if the layout puts it next to the lifeline. */
    public Integer openEndX;
    /** Null if there is no text. Line breaks are real newline characters, not the two characters \n. */
    public String text;
    /** Null if no change set changed the text. A removed text is the empty string with the mark. */
    public TextChangeModel_V001 textChange;
    /** Where the user has put the text, null if it stands centered above the arrow. Moving a text is no change which a
     * change set tracks. */
    public TextPlaceModel_V001 textPlace;
    /** The ID of the activation which the start of the arrow hangs at, null if the file doesn't say and the layout derives
     * it: the activation which the message starts or ends, else the innermost one of the lifeline at the y of the arrow.
     * The editor writes it for every end which hangs at an activation. */
    public String fromActivationId;
    /** The ID of the activation which the end of the arrow hangs at, null if the layout derives it, see
     * {@link #fromActivationId}. */
    public String toActivationId;
    /** True while the editor has the message drawn but not completed yet: the layout shows it at its y without giving it a
     * row, so that nothing moves. Never written to a source, never set by the parser. */
    public boolean isDraft;

    public MessageModel_V001(MessageKind_V001 kind, String fromId, String toId) {
        this.kind = kind;
        this.fromId = fromId;
        this.toId = toId;
    }

    /** @return true if the arrow ends in a dot which belongs to no lifeline */
    public boolean isLost() {
        return toId == null;
    }

    /** @return true if the arrow starts in a dot which belongs to no lifeline */
    public boolean isFound() {
        return fromId == null;
    }

    /** @return true if the arrow leaves a lifeline and comes back to the same one */
    public boolean isSelf() {
        return fromId != null && fromId.equals(toId);
    }

    /** @return true if the arrow starts or ends at the lifeline with the ID */
    public boolean endsAt(String lifelineId) {
        return lifelineId.equals(fromId) || lifelineId.equals(toId);
    }
}
