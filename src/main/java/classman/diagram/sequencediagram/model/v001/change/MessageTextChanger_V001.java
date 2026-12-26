package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.model.v001.change.TextSlot_V001;
import classman.diagram.common.model.v001.change.TextTracking_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;

/**
 * Gives a message a new text. While changes are tracked, the text gets the mark was(changeSet, "old text") of the
 * change set, so that the change can be accepted or rejected. The mark keeps the text from before the change set
 * started, however often it is changed, and goes away if the text is set back to it. The mark inside a message which a
 * change set has added or removed is ignored in the display, so such a message is changed without a mark. The text is
 * optional: the empty text removes it, and a removed one stays as the empty text with the mark.
 */
public class MessageTextChanger_V001 {

    /** Gives the message the text without tracking. The empty text removes the text. */
    public void setText(MessageModel_V001 message, String newText) {
        TextTracking_V001.set(textOf(message), newText, null, false);
    }

    /** Gives the message the text as a change of the change set. */
    public void setText(MessageModel_V001 message, String newText, String changeSet) {
        TextTracking_V001.set(textOf(message), newText, changeSet, message.change == null);
    }

    private static TextSlot_V001 textOf(MessageModel_V001 message) {
        return TextSlot_V001.optional(() -> message.text, text -> message.text = text,
            () -> message.textChange, mark -> message.textChange = mark);
    }
}
