package classman.classdiagram.model.v001.change;

import classman.classdiagram.model.v001.TextChangeModel_V001;

/**
 * Resolves the text marks of a change set in the texts it is given. Accepting keeps the new text, rejecting brings back
 * the backup. An optional text which is empty or has no backup after that is gone: it becomes null.
 */
public class TextSlotResolver_V001 {
    private final String changeSet;
    private final ChangeResolution_V001 resolution;

    public TextSlotResolver_V001(String changeSet, ChangeResolution_V001 resolution) {
        this.changeSet = changeSet;
        this.resolution = resolution;
    }

    /** Gives each text which carries a mark of the change set the text it has after the resolution, without the mark. */
    public void resolve(Iterable<TextSlot_V001> slots) {
        for (TextSlot_V001 slot : slots) {
            if (isMine(slot.mark())) {
                slot.setText(slot.isOptional() ? optional(slot) : mandatory(slot));
                slot.setMark(null);
            }
        }
    }

    private boolean isMine(TextChangeModel_V001 mark) {
        return mark != null && mark.changeSet.equals(changeSet);
    }

    /** A text which always exists: accepting keeps it, rejecting brings back the backup. */
    private String mandatory(TextSlot_V001 slot) {
        if (resolution == ChangeResolution_V001.ACCEPT || slot.mark().backup == null) {
            return slot.text();
        }
        return slot.mark().backup;
    }

    /** A text which may be absent: null if it is empty or didn't exist before. */
    private String optional(TextSlot_V001 slot) {
        String text = resolution == ChangeResolution_V001.ACCEPT ? slot.text() : slot.mark().backup;
        return text == null || text.isEmpty() ? null : text;
    }
}
