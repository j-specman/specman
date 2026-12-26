package classman.diagram.sequencediagram.model.v001;

import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Model of a lifeline: the box at the top with the vertical line below it, for a participant of the sequence. */
public class LifelineModel_V001 extends AbstractDiagramElementModel_V001 {
    public LifelineKind_V001 kind = LifelineKind_V001.LIFELINE;
    public String name;
    /** Null if no change set changed the name. */
    public TextChangeModel_V001 nameChange;
    /** The horizontal position of the middle of the lifeline, null if the layout places it right of the previous one. */
    public Integer x;
    /** The width of the head, null if the texts decide. */
    public Integer width;
    /** The text between the angle brackets without them, null if there is no stereotype. A text which begins with a
     * colon refers to a configuration of the host. */
    public String stereotype;
    /** Null if no change set changed the stereotype. */
    public TextChangeModel_V001 stereotypeChange;
    /** Null if the stereotype has no ID, or there is no stereotype. */
    public String stereotypeId;
    /** Null if no change set added or removed the stereotype. A removed stereotype keeps its text and is shown struck
     * through. */
    public ChangeModel_V001 stereotypeElementChange;
    /** Free text, null if the lifeline has no type. A removed type is the empty string with the mark. */
    public String type;
    /** Null if no change set changed the type. Only for a lifeline which has a type text. */
    public TextChangeModel_V001 typeChange;
    /** The ID of the class in a class model which the type refers to, null for a free text. Only together with a type text. */
    public String typeId;
    /** The tagged values in the order they are shown, below the type. */
    public final List<TaggedValueModel_V001> taggedValues = new ArrayList<>();

    public LifelineModel_V001(String name) {
        this.name = name;
    }

    @Override
    public Set<StyleProperty_V001> styleProperties() {
        return StyleProperty_V001.ALL;
    }
}
