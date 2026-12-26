package classman.model.v001;

import classman.model.v001.shared.AbstractElementModel_V001;

/** Makes a class the association class of a relation: the class stays an ordinary class. A relation has at most one, and a
 * class belongs to at most one relation. The ID of the link is optional. */
public class AssocLinkModel_V001 extends AbstractElementModel_V001 {
    /** The ID of the class which is the association class. */
    public String classId;
    /** The ID of the association, aggregation or composition. */
    public String relationId;

    public AssocLinkModel_V001(String classId, String relationId) {
        this.classId = classId;
        this.relationId = relationId;
    }
}
