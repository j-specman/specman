package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.model.v001.change.TextTracking_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;

/**
 * Gives a note a new text. While changes are tracked, the text gets the mark was(changeSet, "old text") of the change
 * set, so that the change can be accepted or rejected, see {@link TextTracking_V001}. The mark inside a note which a
 * change set has added or removed is ignored in the display, so such a note is changed without a mark. The text is
 * mandatory: it can be changed, but not taken away.
 */
public class NoteTextChanger_V001 {

    /** Gives the note the text without tracking. */
    public void setText(SequenceNoteModel_V001 note, String newText) {
        TextTracking_V001.set(SequenceTextSlots_V001.noteTextOf(note), newText, null, false);
    }

    /** Gives the note the text as a change of the change set. */
    public void setText(SequenceNoteModel_V001 note, String newText, String changeSet) {
        TextTracking_V001.set(SequenceTextSlots_V001.noteTextOf(note), newText, changeSet, note.change == null);
    }
}
