package classman.model.v001;

import classman.model.v001.shared.TextChangeModel_V001;

/** A package of the model tree. */
public class PackageModel_V001 extends AbstractNodeModel_V001 {
    public String name;
    /** Null if no change set changed the name. */
    public TextChangeModel_V001 nameChange;
    /** Whether the package is folded in the model tree, which the file keeps for the next time it is opened. */
    public boolean isCollapsed;

    public PackageModel_V001(String name) {
        this.name = name;
    }
}
