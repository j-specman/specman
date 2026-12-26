package classman.diagram.sequencediagram.model.v001;

import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.Set;

/** Model of a note, the box with the folded corner. It has a place of its own and takes no part in the time of the messages. */
public class SequenceNoteModel_V001 extends AbstractDiagramElementModel_V001 {
    /** The top left corner, null if the source gives none and the layout places the note. */
    public PositionModel_V001 position;
    /** Null if the text decides about the width. The height is always computed. */
    public Integer width;
    /** Line breaks are real newline characters, not the two characters \n. */
    public String text;
    /** Null if no change set changed the text. */
    public TextChangeModel_V001 textChange;

    public SequenceNoteModel_V001(String text) {
        this.text = text;
    }

    @Override
    public Set<StyleProperty_V001> styleProperties() {
        return StyleProperty_V001.ALL;
    }
}
