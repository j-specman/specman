package classman.model.v001;

import classman.classdiagram.model.v001.RelationType_V001;
import classman.common.model.v001.AbstractElementModel_V001;
import classman.common.model.v001.TextChangeModel_V001;

/** An association, aggregation, composition, inheritance, implementation or dependency between elements of the model,
 * named by their IDs. It has no look and no route, those belong to the diagrams. */
public class RelationModel_V001 extends AbstractElementModel_V001 {
    public final RelationType_V001 type;
    /** The ID of the source: the one with the diamond or the subclass. */
    public String fromId;
    /** The ID of the target: the one with the arrowhead, or the superclass or interface. */
    public String toId;
    /** Free text as written, like 1..*, null if the source gives none. Only for association, aggregation and composition. */
    public String fromMultiplicity;
    public String toMultiplicity;
    /** Null if no change set changed the multiplicity. A removed multiplicity is the empty string with the mark. */
    public TextChangeModel_V001 fromMultiplicityChange;
    public TextChangeModel_V001 toMultiplicityChange;
    /** True for an arrowhead at the source. Never for aggregation and composition, whose source has the diamond. */
    public boolean fromArrow;
    /** True for an arrowhead at the target. */
    public boolean toArrow;
    /** Null if there is no label. */
    public String label;
    /** Null if no change set changed the label. A removed label is the empty string with the mark. */
    public TextChangeModel_V001 labelChange;

    public RelationModel_V001(RelationType_V001 type, String fromId, String toId) {
        this.type = type;
        this.fromId = fromId;
        this.toId = toId;
    }
}
