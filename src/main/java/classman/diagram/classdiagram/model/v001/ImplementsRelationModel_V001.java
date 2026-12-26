package classman.diagram.classdiagram.model.v001;

import classman.model.v001.shared.RelationType_V001;

/** Model of an implements relation: the source class implements the target interface. No multiplicities. */
public class ImplementsRelationModel_V001 extends AbstractRelationModel_V001 {

    public ImplementsRelationModel_V001(String fromId, String toId) {
        super(RelationType_V001.IMPLEMENTS, fromId, toId);
    }
}
