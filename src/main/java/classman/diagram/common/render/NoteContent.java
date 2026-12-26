package classman.diagram.common.render;

import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

/** What the layout of a note needs to know about it, whichever kind of diagram it belongs to. */
public class NoteContent {
    /** Line breaks are real newline characters. */
    public final String text;
    /** Null if no change set changed the text. */
    public final TextChangeModel_V001 textChange;
    /** Null if no change set added or removed the note. */
    public final ChangeModel_V001 change;
    public final boolean isRemoved;
    /** Null if the text decides about the width. */
    public final Integer width;
    public final StyleColors colors;

    public NoteContent(String text, TextChangeModel_V001 textChange, ChangeModel_V001 change, boolean isRemoved,
                       Integer width, StyleColors colors) {
        this.text = text;
        this.textChange = textChange;
        this.change = change;
        this.isRemoved = isRemoved;
        this.width = width;
        this.colors = colors;
    }
}
