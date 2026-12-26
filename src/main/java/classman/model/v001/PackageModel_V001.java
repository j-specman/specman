package classman.model.v001;

import classman.common.model.v001.TextChangeModel_V001;

/** A package of the model tree. */
public class PackageModel_V001 extends AbstractNodeModel_V001 {
    public String name;
    /** Null if no change set changed the name. */
    public TextChangeModel_V001 nameChange;

    public PackageModel_V001(String name) {
        this.name = name;
    }
}
