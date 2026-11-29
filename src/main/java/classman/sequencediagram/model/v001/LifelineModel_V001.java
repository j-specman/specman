package classman.sequencediagram.model.v001;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.common.model.v001.TextChangeModel_V001;

/** Model of a lifeline: the box at the top with the vertical line below it, for a participant of the sequence. */
public class LifelineModel_V001 extends AbstractElementModel_V001 {
    public LifelineKind_V001 kind = LifelineKind_V001.LIFELINE;
    public String name;
    /** Null if no change set changed the name. */
    public TextChangeModel_V001 nameChange;
    /** The horizontal position of the middle of the lifeline, null if the layout places it right of the previous one. */
    public Integer x;
    /** The width of the head, null if the texts decide. */
    public Integer width;
    /** Free text, null if the lifeline has no type. A removed type is the empty string with the mark. */
    public String type;
    /** Null if no change set changed the type. Only for a lifeline which has a type text. */
    public TextChangeModel_V001 typeChange;
    /** The ID of the class in a class model which the type refers to, null for a free text. Only together with a type text. */
    public String typeId;

    public LifelineModel_V001(String name) {
        this.name = name;
    }
}
